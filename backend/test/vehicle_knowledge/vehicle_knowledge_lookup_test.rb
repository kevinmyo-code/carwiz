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

  teardown { [ PackRecall, PackComplaintCount, VehicleKnowledgePack, NhtsaModelList ].each(&:delete_all) }

  def look_up(api, **options) = VehicleKnowledgeLookup.new(api, **options).call(make: "BMW", model: "M3", model_year: 2011)

  def timed
    started = Process.clock_gettime(Process::CLOCK_MONOTONIC)
    [ yield, Process.clock_gettime(Process::CLOCK_MONOTONIC) - started ]
  end

  def wait_for_pack
    give_up = 5.seconds.from_now
    sleep 0.02 until VehicleKnowledgePack.uncached { VehicleKnowledgePack.exists? } || Time.current > give_up
  end

  test "a second lookup of a car that is being fetched answers at once, and NHTSA is asked once" do
    nhtsa = SlowNhtsa.new(0.1)
    lookups = Array.new(2) { Thread.new { timed { look_up(nhtsa.api) } } }

    found, waiting = lookups.map(&:value).sort_by { it.first.is_a?(VehicleKnowledgeLookup::Found) ? 0 : 1 }

    assert_kind_of VehicleKnowledgeLookup::Found, found.first
    assert_equal VehicleKnowledgeLookup::Unavailable.new("another lookup of this car is fetching it from NHTSA"), waiting.first
    assert_operator waiting.last, :<, 0.25
    assert_operator found.last, :>=, 0.5
    assert_equal 1, VehicleKnowledgePack.count
    assert_equal M3_PATHS, nhtsa.request_paths.sort
  end

  test "a lookup while another refreshes the car gets the kept copy at once" do
    look_up(NhtsaFixtures.new.api)
    travel 8.days
    nhtsa = SlowNhtsa.new(0.1)
    refreshing = Thread.new { look_up(nhtsa.api) }
    sleep 0.05

    kept, waited_s = timed { look_up(nhtsa.api) }
    refreshing.join

    assert_kind_of VehicleKnowledgeLookup::Found, kept
    assert_not NhtsaCache.fresh?(kept.pack)
    assert_operator waited_s, :<, 0.25
  ensure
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

  test "a fetch that runs out of its budget serves the kept copy with its date" do
    kept = look_up(NhtsaFixtures.new.api).pack
    travel 8.days

    answer = look_up(SlowNhtsa.new(0.05).api, fetch_budget_s: 0.12)

    assert_equal kept.id, answer.pack.id
    assert_not NhtsaCache.fresh?(answer.pack)
  ensure
    travel_back
  end

  test "a lookup stops waiting after its answer time, and the fetch goes on to fill the cache" do
    nhtsa = SlowNhtsa.new(0.05)

    answer, waited_s = timed { look_up(nhtsa.api, answer_wait_s: 0.05) }
    wait_for_pack

    assert_kind_of VehicleKnowledgeLookup::Unavailable, answer
    assert_match "did not answer within 0.05 s", answer.reason
    assert_operator waited_s, :<, 0.2
    assert_equal M3_PATHS, nhtsa.request_paths.sort
    assert_kind_of VehicleKnowledgeLookup::Found, look_up(nhtsa.api)
    assert_empty nhtsa.request_paths
  end
end
