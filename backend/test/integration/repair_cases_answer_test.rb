require "test_helper"

class RepairCasesAnswerTest < ActionDispatch::IntegrationTest
  include RepairCaseRows

  KEY = "test-admin-key-0123456789abcdef".freeze
  SHARED = Rails.root.join("../tools/evals/repair_cases_answer.json")
  NINE = Time.utc(2026, 12, 22, 9)
  BEFORE = {
    "stored" => [ "P0301" ], "pending" => [], "permanent" => nil, "freeze_frame" => { "code" => "P0301", "values" => { "EngineSpeed" => 780.0, "CoolantTemperature" => 88.0 } },
    "outside_c" => -4.0, "pressure_kpa" => 99.0,
    "readings" => { "CoolantTemperature" => { "low" => 71.0, "middle" => 90.0, "high" => 97.0, "samples" => 212 }, "LongTermFuelTrimBank1" => { "low" => -3.1, "middle" => 1.6, "high" => 4.7, "samples" => 212 } }
  }.freeze
  AFTER = {
    "stored" => [], "pending" => [], "permanent" => [ "P0301" ], "freeze_frame" => nil, "outside_c" => nil, "pressure_kpa" => nil,
    "readings" => { "CoolantTemperature" => { "low" => 80.0, "middle" => 91.0, "high" => 96.0, "samples" => 340 } }
  }.freeze
  EVIDENCE = { "gearbox" => "Manual", "speeds" => 6, "miles" => 145_000, "cost_cents" => 18_500, "codes_back" => [], "before" => BEFORE, "after" => AFTER }.freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def numbered(n) = format("00000000-0000-4000-8000-%012d", n)

  test "the answer is the one that the export's self-test reads" do
    keep_case(outcome_id: numbered(1), sent: NINE, last_sent: NINE + 9.hours, codes: [ "p0301", "<script>" ], grade: "gold", guess_version: "0.8.0", evidence: EVIDENCE)
    keep_case(outcome_id: numbered(2), sent: NINE + 1.hour, last_sent: NINE + 10.hours, platform: "ios", car: CAR.merge("year" => 2014, "make" => "Mercedes Benz", "model" => "C 300", "engine_liters" => 1.991),
      codes: [ "P0171", "P0174" ], ranked: [ "vacuum_leak" ], fixed: "maf_sensor", result: "failed")
    keep_case(outcome_id: numbered(3), sent: NINE + 2.hours, last_sent: NINE + 11.hours, car: CAR.transform_values { nil }, codes: [], symptom: "leak",
      ranked: %w[valve_cover_gasket oil_pan_gasket rear_main_seal oil_filter drain_plug], fixed: "valve_cover_gasket", proof: "driver", days_to_result: 0,
      evidence: EVIDENCE.transform_values { nil }.merge("codes_back" => []))
    keep_case(outcome_id: numbered(4), sent: NINE + 3.days, guess_version: "0.8.0", codes: [ "P0442" ], ranked: [ "gas_cap" ], result: "open", fixed: nil, proof: nil, days_to_result: nil)
    keep_case(outcome_id: numbered(5), sent: Time.utc(2026, 12, 20))

    get "/repair_cases", params: { use: "learn_repairs", since: "2025-12-22T00:00:00Z" }, headers: { "X-Otto-Admin-Key" => KEY }

    assert_equal JSON.parse(SHARED.read), response.parsed_body, <<~SAY
      GET /repair_cases no longer answers what tools/evals/repair_cases_answer.json holds, and tools/evals/export_repairs.py reads that shape.
      If the change is meant, put the new answer in that file, then make tools/evals/export_repairs_selftest.py pass.
    SAY
  end
end
