require "test_helper"

class NhtsaApiTest < ActiveSupport::TestCase
  Canned = Struct.new(:status, :body) do
    def get(_path, _query, **) = [ status, body ]
  end

  def canned(status, body) = NhtsaApi.new(Canned.new(status, body))

  test "recalls carry NHTSA's day-first report date" do
    recalls = NhtsaFixtures.new.api.recalls(make: "BMW", model: "M3", model_year: 2011)

    inflator = recalls.find { it.campaign_number == "20V017000" }
    assert_equal 4, recalls.length
    assert_equal Date.new(2020, 1, 15), inflator.reported_on
    assert_equal "AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE", inflator.component
  end

  test "a recall that tells owners to park the car says so, and an old recall without the flag does not" do
    recalls = NhtsaFixtures.new.api.recalls(make: "BMW", model: "330I", model_year: 2004).index_by(&:campaign_number)

    assert recalls.fetch("20V018000").park_it
    assert_not recalls.fetch("07E023000").park_it
  end

  test "complaints keep their month-first filing date and leave out the owner's words and VIN" do
    complaints = NhtsaFixtures.new.api.complaints(make: "BMW", model: "M3", model_year: 2011)

    assert_equal 25, complaints.length
    assert_equal Date.new(2023, 9, 5), complaints.map(&:filed_on).max
    assert_equal %i[odi_number components filed_on crash fire injuries deaths], NhtsaComplaint.members
  end

  test "a component whose name holds a comma and a space stays one component" do
    body = { count: 1, message: "Results returned successfully", results: [
      { odiNumber: 1, components: "SERVICE BRAKES, HYDRAULIC,ENGINE", dateComplaintFiled: "08/07/2025",
        crash: false, fire: false, numberOfInjuries: 0, numberOfDeaths: 0 }
    ] }.to_json

    complaint = canned(200, body).complaints(make: "FORD", model: "F-150", model_year: 2013).sole

    assert_equal [ "SERVICE BRAKES, HYDRAULIC", "ENGINE" ], complaint.components
  end

  test "NHTSA's 400 with an empty result list means no records for that name" do
    api = NhtsaFixtures.new.api

    assert_empty api.complaints(make: "FORD", model: "F-150", model_year: 2013)
    assert_empty api.recalls(make: "FORD", model: "F-150 SUPERCAB", model_year: 2013)
  end

  test "any other failed answer is a failure, never an empty list" do
    [
      canned(400, { error: "bad request" }.to_json),
      canned(500, { count: 0, message: "Results returned successfully", results: [] }.to_json),
      canned(200, "<html>maintenance</html>"),
      canned(200, { count: 1, results: [ { odiNumber: 1 } ] }.to_json)
    ].each do |api|
      assert_raises(NhtsaApi::Unavailable) { api.complaints(make: "FORD", model: "F-150", model_year: 2013) }
    end
  end

  test "a read within a budget gives each NHTSA call no longer than the budget left" do
    waits = []
    transport = Object.new
    transport.define_singleton_method(:get) do |_path, _query, wait_s:, **|
      waits << wait_s
      [ 200, { Count: 0, Message: "Results returned successfully", results: [] }.to_json ]
    end

    NhtsaApi.new(transport).within(2).recalls(make: "BMW", model: "M3", model_year: 2011)

    assert_in_delta 2, waits.sole, 0.1
    assert_operator waits.sole, :<=, 2
  end

  test "a model list longer than one page is read to the end" do
    models = NhtsaFixtures.new.api.models(make: "FORD", model_year: 2013)

    assert_includes models, "F-150 SUPERCAB"
    assert_includes models, "TRANSIT CONNECT"
  end

  test "a model list adds the decoder's names for the make, which name the model numbers NHTSA files recalls under" do
    models = NhtsaFixtures.new.api.models(make: "BMW", model_year: 2004)

    assert_includes models, "3 SERIES"
    assert_includes models, "330I"
    assert_includes NhtsaFixtures.new.api.models(make: "FORD", model_year: 2013), "F-150"
  end

  test "a model list leaves out decoder names of other makes that hold the make's name" do
    models = NhtsaFixtures.new.api.models(make: "FORD", model_year: 2013)

    assert_not_includes models, "BRADFORD BUILT"
    assert_equal models.uniq, models
  end
end
