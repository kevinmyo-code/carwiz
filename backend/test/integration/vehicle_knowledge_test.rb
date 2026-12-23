require "test_helper"

class VehicleKnowledgeTest < ActionDispatch::IntegrationTest
  setup do
    @token = register
    @nhtsa = NhtsaFixtures.new
    @kept_api = NhtsaApi.shared
    NhtsaApi.shared = @nhtsa.api
  end

  teardown { NhtsaApi.shared = @kept_api }

  def while_nhtsa_fetch_answers(missed)
    await = NhtsaFetch.method(:await)
    NhtsaFetch.define_singleton_method(:await) { |*| missed }
    yield
  ensure
    NhtsaFetch.define_singleton_method(:await, await)
  end

  def look_up(make, model, model_year, token: @token)
    get "/vehicle_knowledge", params: { make:, model:, model_year: }, headers: bearer(token)
  end

  test "a known car gets its recalls and complaint counts, each with its evidence kind" do
    look_up("BMW", "M3", 2011)

    assert_response :ok
    pack = response.parsed_body
    assert_equal "exact", pack["matched_as"]
    assert_equal [ "M3" ], pack["nhtsa_models"]
    assert_equal false, pack["stale"]
    assert_equal 4, pack["recalls"].length
    assert_equal "20V017000", pack["recalls"].first["campaign_number"]
    assert_equal "2020-01-15", pack["recalls"].first["reported_on"]
    assert_equal [ "Recall" ], pack["recalls"].pluck("evidence").uniq
    assert_equal "OwnerReports", pack["complaints"]["evidence"]
    assert_equal 25, pack["complaints"]["total"]
    assert_equal pack["complaints"]["components"].pluck("complaints").sort.reverse, pack["complaints"]["components"].pluck("complaints")
    assert_equal %w[OwnerReports Recall], pack["sources"].pluck("evidence").sort
  end

  test "complaint counts carry counts and a date, and no owner's words" do
    look_up("BMW", "M3", 2011)

    assert_equal %w[evidence total components], response.parsed_body["complaints"].keys
    assert_equal %w[complaints component crashes deaths fires injuries newest_filed_on],
      response.parsed_body["complaints"]["components"].first.keys.sort
  end

  test "one complaint filed under several NHTSA names counts once" do
    look_up("FORD", "F-150", 2013)

    assert_response :ok
    pack = response.parsed_body
    assert_equal "exact", pack["matched_as"]
    assert_equal 25, pack["complaints"]["total"]
    assert_equal 3, pack["recalls"].length
    assert_includes pack["complaints"]["components"].pluck("component"), "SERVICE BRAKES, HYDRAULIC"
  end

  test "a BMW series gets the recalls NHTSA files under its model numbers" do
    look_up("BMW", "3 Series", 2004)

    assert_response :ok
    assert_includes response.parsed_body["recalls"].pluck("campaign_number"), "20V018000"
    assert_equal 5, response.parsed_body["recalls"].length
    assert_equal 25, response.parsed_body["complaints"]["total"]
  end

  test "a make typed without NHTSA's hyphen gets its recalls" do
    look_up("Mercedes Benz", "C300", 2015)

    assert_response :ok
    assert_equal [ "C-CLASS", "C-CLASS SAB", "C300" ], response.parsed_body["nhtsa_models"]
    assert_equal 11, response.parsed_body["recalls"].length
  end

  test "each recall names every NHTSA model it was filed under" do
    look_up("BMW", "3 Series", 2004)

    pack = response.parsed_body
    filed_under = pack["recalls"].index_by { it["campaign_number"] }.transform_values { it["filed_under"] }
    assert_equal %w[325I 325XI 330I 330XI], filed_under.fetch("14V428000").sort
    assert pack["recalls"].all? { it["filed_under"].any? && (it["filed_under"] - pack["nhtsa_models"]).empty? }
  end

  test "a car looked up again within 7 days is answered from the cache" do
    look_up("BMW", "M3", 2011)
    @nhtsa.request_paths

    travel 6.days
    look_up("bmw", " m3 ", 2011)

    assert_response :ok
    assert_empty @nhtsa.request_paths
  end

  test "a car older than 7 days is fetched again" do
    look_up("BMW", "M3", 2011)
    @nhtsa.request_paths

    travel 8.days
    look_up("BMW", "M3", 2011)

    assert_response :ok
    assert_equal false, response.parsed_body["stale"]
    assert_includes @nhtsa.request_paths, "recalls/recallsByVehicle"
  end

  test "when NHTSA fails, an old copy is served with its date" do
    look_up("BMW", "M3", 2011)
    fetched_at = response.parsed_body["fetched_at"]

    travel 8.days
    @nhtsa.go_down
    look_up("BMW", "M3", 2011)

    assert_response :ok
    assert_equal true, response.parsed_body["stale"]
    assert_equal fetched_at, response.parsed_body["fetched_at"]
    assert_equal 4, response.parsed_body["recalls"].length
  end

  test "a car never fetched while NHTSA is down is unavailable, not a car with no recalls" do
    @nhtsa.go_down
    look_up("BMW", "M3", 2011)

    assert_response :service_unavailable
    assert_equal "unavailable", response.parsed_body["status"]
    assert_nil response.parsed_body["recalls"]
  end

  test "a car never fetched whose fetch is still under way says it is loading, not unavailable" do
    while_nhtsa_fetch_answers(NhtsaFetch::Fetching.new("another lookup of this car is fetching it from NHTSA")) do
      look_up("BMW", "M3", 2011)
    end

    assert_response :service_unavailable
    assert_equal "loading", response.parsed_body["status"]
    assert_nil response.parsed_body["recalls"]
  end

  test "a car whose fetch could not start for lack of room is unavailable, not loading" do
    while_nhtsa_fetch_answers(NhtsaFetch::Missed.new("10 NHTSA fetches are already under way")) do
      look_up("BMW", "M3", 2011)
    end

    assert_response :service_unavailable
    assert_equal "unavailable", response.parsed_body["status"]
  end

  test "a model NHTSA does not list is not found, which is not a car with no recalls" do
    look_up("BMW", "Corolla", 2011)

    assert_response :not_found
    assert_equal({ "matched_as" => "none" }, response.parsed_body)
  end

  test "a make NHTSA does not know is not found and leaves no model list behind" do
    look_up("NotAMake", "M3", 2011)

    assert_response :not_found
    assert_equal({ "matched_as" => "none" }, response.parsed_body)
    assert_not NhtsaModelList.exists?(make: "NOTAMAKE")
  end

  test "an install gets a set number of lookups an hour, then waits for the next hour" do
    KnowledgeLookupHour::PER_HOUR.times { look_up("BMW", "M3", 2011) }
    assert_response :ok

    look_up("BMW", "M3", 2011)

    assert_response :too_many_requests
    assert_equal KnowledgeLookupHour::PER_HOUR, response.parsed_body["lookups_per_hour"]
    assert_includes 1..3600, Integer(response.headers["Retry-After"])
    look_up("BMW", "M3", 2011, token: register)
    assert_response :ok
    travel 1.hour
    look_up("BMW", "M3", 2011)
    assert_response :ok
    assert_equal [ 1 ], KnowledgeLookupHour.where(install_id: Install.authenticate(@token).id).pluck(:lookups)
  end

  test "a lookup without a known install token is refused before NHTSA is called" do
    look_up("BMW", "M3", 2011, token: "not-a-token")

    assert_response :unauthorized
    assert_empty @nhtsa.request_paths
  end

  test "a lookup without a usable make, model, or year is a bad request" do
    [
      { make: "BMW", model_year: 2011 },
      { make: "BMW", model: " ", model_year: 2011 },
      { make: "BMW", model: "M3" * 40, model_year: 2011 },
      { make: "BMW", model: "M3".ljust(65), model_year: 2011 },
      { make: "BMW", model: "M\u00003", model_year: 2011 },
      { make: "BMW", model: "M3", model_year: 1800 },
      { make: "BMW", model: "M3", model_year: "2011.5" },
      { make: "BMW", model: "M3", model_year: "02011" },
      { make: "BMW", model: "M3", model_year: Date.current.year + 3 }
    ].each do |params|
      get "/vehicle_knowledge", params:, headers: bearer(@token)
      assert_response :bad_request, params.inspect
    end
    assert_empty @nhtsa.request_paths
  end
end
