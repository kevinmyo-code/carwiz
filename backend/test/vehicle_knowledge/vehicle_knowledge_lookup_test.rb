require "test_helper"

class VehicleKnowledgeLookupTest < ActiveSupport::TestCase
  self.use_transactional_tests = false

  M3_PATHS = [
    "api/vehicles/GetModelsForMakeYear/make/BMW/modelyear/2011", "complaints/complaintsByVehicle",
    "recalls/recallsByVehicle", "vehicles/models", "vehicles/models"
  ].freeze

  class SlowNhtsa < NhtsaFixtures
    def initialize(delay_s)
      super()
      @delay_s = delay_s
    end

    def get(...)
      sleep @delay_s
      super
    end
  end

  class GatedNhtsa < NhtsaFixtures
    attr_reader :asked

    def initialize
      super
      @asked = Thread::Queue.new
      @gate = Concurrent::Event.new
    end

    def open = @gate.set

    def get(...)
      @asked << true
      @gate.wait
      super
    end
  end

  class ModelsOnlyNhtsa < NhtsaFixtures
    def get(path, ...)
      raise NhtsaApi::Unavailable, "NHTSA #{path} did not answer" if %w[recalls complaints].any? { path.start_with?(it) }
      super
    end
  end

  teardown { [ PackRecall, PackComplaintCount, VehicleKnowledgePack, NhtsaModelList ].each(&:delete_all) }

  def look_up(api, **options) = VehicleKnowledgeLookup.new(api, **options).call(make: "BMW", model: "M3", model_year: 2011)

  def wait_until_asked(nhtsa) = assert(nhtsa.asked.pop(timeout: 5), "NHTSA was never asked")

  def wait_for_pack
    give_up = 5.seconds.from_now
    sleep 0.02 until VehicleKnowledgePack.uncached { VehicleKnowledgePack.exists? } || Time.current > give_up
  end

  test "a second lookup of a car that is being fetched answers at once that it is loading, and NHTSA is asked once" do
    nhtsa = GatedNhtsa.new
    fetching = Thread.new { look_up(nhtsa.api, answer_wait_s: 60) }
    wait_until_asked(nhtsa)

    waiting = Thread.new { look_up(nhtsa.api, answer_wait_s: 60) }

    assert waiting.join(5), "the lookup waited for the fetch"
    assert_equal VehicleKnowledgeLookup::Loading.new("another lookup of this car is fetching it from NHTSA"), waiting.value
    nhtsa.open
    assert_kind_of VehicleKnowledgeLookup::Found, fetching.value
    assert_equal 1, VehicleKnowledgePack.count
    assert_equal M3_PATHS, nhtsa.request_paths.sort
  ensure
    nhtsa.open
    fetching.join
  end

  test "a lookup while another refreshes the car gets the kept copy at once" do
    look_up(NhtsaFixtures.new.api)
    travel 8.days
    nhtsa = GatedNhtsa.new
    refreshing = Thread.new { look_up(nhtsa.api) }
    wait_until_asked(nhtsa)

    lookup = Thread.new { look_up(nhtsa.api, answer_wait_s: 60) }

    assert lookup.join(5), "the lookup waited for the refresh"
    assert_kind_of VehicleKnowledgeLookup::Found, lookup.value
    assert_not NhtsaCache.fresh?(lookup.value.pack)
  ensure
    nhtsa.open
    refreshing.join
    travel_back
  end

  test "a fetch that runs out of its budget stops asking NHTSA, and a car never fetched is unavailable" do
    nhtsa = SlowNhtsa.new(0.05)

    answer = look_up(nhtsa.api, fetch_budget_s: 0.12)

    assert_kind_of VehicleKnowledgeLookup::Unavailable, answer
    assert_match "was not asked: the lookup used its 0.12 s", answer.reason
    assert_operator nhtsa.request_paths.length, :<, M3_PATHS.length
    assert_equal 0, VehicleKnowledgePack.count
  end

  test "a fetch that gets only the model list keeps it, so the next one starts further on" do
    look_up(ModelsOnlyNhtsa.new.api)
    nhtsa = NhtsaFixtures.new

    assert_kind_of VehicleKnowledgeLookup::Found, look_up(nhtsa.api)
    assert_equal %w[complaints/complaintsByVehicle recalls/recallsByVehicle], nhtsa.request_paths.sort
  end

  test "recalls and complaints are asked for at once, because each can take many seconds" do
    look_up(ModelsOnlyNhtsa.new.api)
    nhtsa = GatedNhtsa.new
    fetching = Thread.new { look_up(nhtsa.api, answer_wait_s: 60) }

    2.times { wait_until_asked(nhtsa) }
  ensure
    nhtsa.open
    fetching.join
  end

  test "a fetch that runs out of its budget serves the kept copy with its date" do
    kept = look_up(NhtsaFixtures.new.api).pack
    travel 8.days

    answer = look_up(SlowNhtsa.new(0.05).api, fetch_budget_s: 0.12)

    assert_equal kept.id, answer.pack.id
    assert_not NhtsaCache.fresh?(answer.pack)
  ensure
    travel_back
  end

  test "a lookup stops waiting after its answer time and says it is loading, and the fetch goes on to fill the cache" do
    nhtsa = GatedNhtsa.new

    answer = look_up(nhtsa.api, answer_wait_s: 0.05)
    nhtsa.open
    wait_for_pack

    assert_kind_of VehicleKnowledgeLookup::Loading, answer
    assert_match "did not answer within 0.05 s", answer.reason
    assert_equal M3_PATHS, nhtsa.request_paths.sort
    assert_kind_of VehicleKnowledgeLookup::Found, look_up(nhtsa.api)
    assert_empty nhtsa.request_paths
  end
end
