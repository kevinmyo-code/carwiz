require "test_helper"

class VehicleKnowledgeLookupTest < ActiveSupport::TestCase
  self.use_transactional_tests = false

  class SlowNhtsa < NhtsaFixtures
    def get(...)
      sleep 0.05
      super
    end
  end

  teardown { [ PackRecall, PackComplaintCount, VehicleKnowledgePack, NhtsaModelList ].each(&:delete_all) }

  test "two lookups of the same car at once fetch it from NHTSA once and store one pack" do
    nhtsa = SlowNhtsa.new
    lookups = Array.new(2) do
      Thread.new { VehicleKnowledgeLookup.new(nhtsa.api).call(make: "BMW", model: "M3", model_year: 2011) }
    end

    found = lookups.map(&:value)

    assert_equal [ VehicleKnowledgeLookup::Found ], found.map(&:class).uniq
    assert_equal 1, found.map { it.pack.id }.uniq.length
    assert_equal 1, VehicleKnowledgePack.count
    assert_equal [ "api/vehicles/GetModelsForMakeYear/make/BMW/modelyear/2011", "complaints/complaintsByVehicle", "recalls/recallsByVehicle", "vehicles/models", "vehicles/models" ],
      nhtsa.request_paths.sort
  end
end
