require "test_helper"

class CarBuildsTest < ActionDispatch::IntegrationTest
  include CapturedLog

  TARGET = CarBuilderTarget.parse("https://builder.example", "ab" * 32)
  NOON = Time.utc(2026, 12, 23, 12)

  setup do
    @before = Rails.configuration.x.car_builder
    Rails.configuration.x.car_builder = TARGET
    travel_to NOON
    @phone = register
  end

  teardown { Rails.configuration.x.car_builder = @before }

  test "a build gives the phone a pass that only the builder's secret can make" do
    ask("a")

    assert_response :created
    upload = response.parsed_body.fetch("upload")
    until_s = (NOON + 2.hours).to_i
    assert_equal "https://builder.example/builds/#{id("a")}", upload["url"]
    assert_equal "2026-12-23T14:00:00Z", upload["expires_at"]
    digest = OpenSSL::HMAC.digest("SHA256", [ "ab" * 32 ].pack("H*"), "pass\nphotos\n#{id("a")}\n#{until_s}")
    assert_equal "#{until_s}.#{Base64.urlsafe_encode64(digest, padding: false)}", upload["pass"]
    assert_equal({ "build_id" => id("a"), "state" => "waiting", "reason" => nil, "finished_builds" => 0 }, seen("a"))
  end

  test "asking again for a running build renews its pass and counts nothing" do
    ask("a")
    travel 1.hour
    ask("a")

    assert_response :created
    assert_equal "2026-12-23T15:00:00Z", response.parsed_body.dig("upload", "expires_at")
    assert_equal 1, CarBuild.count
  end

  test "a ready car comes with a pass to fetch it, and counts" do
    ask("a")
    outcome("a", state: "ready")

    assert_response :no_content
    shown = seen("a")
    assert_equal [ "ready", 1 ], shown.values_at("state", "finished_builds")
    assert_equal "https://builder.example/builds/#{id("a")}", shown.dig("car", "url")
    assert_equal 1500, CarBuild.sole.seconds
    ask("a")
    assert_equal [ 409, "build_is_over" ], refused
  end

  test "a failed build says why, does not count, and leaves room for another" do
    ask("a")
    outcome("a", state: "failed", reason: "no_car_found")

    assert_equal({ "build_id" => id("a"), "state" => "failed", "reason" => "no_car_found", "finished_builds" => 0 }, seen("a"))
    ask("b")
    assert_response :created
  end

  test "a repeated outcome changes nothing" do
    ask("a")
    outcome("a", state: "ready")
    outcome("a", state: "failed", reason: "training_failed")

    assert_response :no_content
    assert_equal "ready", seen("a")["state"]
  end

  test "a car can be built again after mods, up to the daily limit" do
    %w[a b c].each do |name|
      ask(name)
      assert_response :created
      outcome(name, state: "ready")
    end
    ask("d")
    assert_equal [ 429, "daily_limit" ], refused
    assert_equal 3, seen("a")["finished_builds"]

    travel 1.day
    ask("d")
    assert_response :created
  end

  test "a phone builds one car at a time, until a builder has been silent for four hours" do
    ask("a")
    ask("b")
    assert_equal [ 409, "one_at_a_time" ], refused

    travel 4.hours + 1.second
    assert_equal [ "failed", "builder_silent" ], seen("a").values_at("state", "reason")
    ask("b")
    assert_response :created
  end

  test "a build that the phone gives up leaves room for another, and still counts for the day" do
    %w[a b c].each do |name|
      ask(name)
      assert_response :created
      2.times { give_up(name) }
      assert_response :no_content
    end

    assert_equal [ "failed", "given_up" ], seen("a").values_at("state", "reason")
    ask("d")
    assert_equal [ 429, "daily_limit" ], refused
  end

  test "the builder drops the car of a build that the phone gave up" do
    ask("a")
    give_up("a")
    outcome("a", state: "ready")

    assert_response :gone
    assert_equal "failed", seen("a")["state"]
  end

  test "a ready car stays ready when its build is given up, and a stranger gives up nothing" do
    ask("a")
    give_up("a", as: register)
    assert_equal [ 404, "no_build" ], refused
    outcome("a", state: "ready")
    give_up("a")

    assert_equal "ready", seen("a")["state"]
  end

  test "all installs together have a daily limit" do
    CarBuildDay.take(Date.current) until CarBuildDay.used_up?(Date.current)

    ask("a")
    assert_equal [ 429, "all_installs_limit" ], refused
  end

  test "the builds of a day stay counted when their install is deleted" do
    ask("a")
    delete "/install", headers: bearer(@phone)

    assert_empty CarBuild.all
    assert_equal 1, CarBuildDay.used_on(Date.current)
  end

  test "a refused build is not counted for the day" do
    ask("a")
    ask("b")
    ask("a", as: register)

    assert_equal [ 400, "build_id is not free" ], refused
    assert_equal 1, CarBuildDay.used_on(Date.current)
  end

  test "the finished cars of an account count on each of its phones" do
    second = register
    user = User.create!(provider: "google", subject: "sam")
    [ @phone, second ].each { |token| Install.authenticate(token).update!(user:) }
    ask("a")
    outcome("a", state: "ready")
    ask("b", as: second)

    assert_equal 1, seen("b", as: second)["finished_builds"]
  end

  test "a phone sees only its own builds, and cannot take another phone's id" do
    ask("a")
    stranger = register

    get "/car_builds/#{id("a")}", headers: bearer(stranger)
    assert_equal [ 404, "no_build" ], refused
    ask("a", as: stranger)
    assert_equal [ 400, "build_id is not free" ], refused
  end

  test "an outcome needs a fresh signature over its own body" do
    ask("a")
    good = { build_id: id("a"), state: "ready", reason: nil, seconds: 9 }.to_json
    sent_at = NOON.to_i.to_s
    signature = TARGET.sign("outcome", sent_at, good)

    [ [ good, sent_at, "x" ], [ good.sub("9", "8"), sent_at, signature ], [ good, nil, signature ], [ good, (NOON.to_i + 1).to_s, signature ] ].each do |body, at, signed|
      deliver(body, at, signed)
      assert_response :unauthorized
    end
    travel 6.minutes
    deliver(good, sent_at, signature)
    assert_response :unauthorized
    assert_predicate CarBuild.sole, :waiting?
  end

  test "bad requests and bad outcomes are refused" do
    [ {}, { build_id: "short", photos: 30 }, { build_id: id("a"), photos: 19 }, { build_id: id("a"), photos: "30" }, { build_id: id("a"), photos: 30, plate: "x" } ].each do |body|
      post "/car_builds", params: body, headers: bearer(@phone), as: :json
      assert_response :bad_request, body.to_s
    end
    ask("a")
    [ { state: "ready", reason: "why" }, { state: "failed" }, { state: "waiting" }, { state: "failed", reason: "C:\\photos" }, { state: "ready", seconds: -1 } ].each do |fields|
      outcome("a", **fields)
      assert_response :bad_request, fields.to_s
    end
    outcome("gone", state: "ready")
    assert_response :gone
  end

  test "without a builder every build answers 503, and no outcome is believed" do
    Rails.configuration.x.car_builder = nil
    ask("a")
    assert_equal [ 503, "builder_not_configured" ], refused
    outcome("a", state: "ready")
    assert_response :unauthorized
  end

  test "the log holds the outcome and neither the build id nor the pass" do
    ask("a")
    log = capture_log { outcome("a", state: "failed", reason: "no_car_found") }

    assert_includes log, "car_build state=failed reason=no_car_found seconds=1500"
    assert_not_includes log, TARGET.sign("outcome")
  end

  private

  def id(name) = name.ljust(22, "0")

  def ask(name, as: @phone) = post("/car_builds", params: { build_id: id(name), photos: 84 }, headers: bearer(as), as: :json)

  def give_up(name, as: @phone) = delete("/car_builds/#{id(name)}", headers: bearer(as))

  def seen(name, as: @phone)
    get "/car_builds/#{id(name)}", headers: bearer(as)
    assert_response :ok
    response.parsed_body.to_h
  end

  def refused = [ response.status, response.parsed_body["error"] ]

  def outcome(name, state:, reason: nil, seconds: 1500)
    body = { build_id: id(name), state:, reason:, seconds: }.to_json
    sent_at = Time.current.to_i.to_s
    deliver(body, sent_at, TARGET.sign("outcome", sent_at, body))
  end

  def deliver(body, sent_at, signature)
    post "/car_build_outcomes", params: body, headers: { "Content-Type" => "application/json", "X-Otto-Sent-At" => sent_at, "X-Otto-Signature" => signature }.compact
  end
end
