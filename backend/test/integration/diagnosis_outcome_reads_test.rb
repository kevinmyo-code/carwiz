require "test_helper"

class DiagnosisOutcomeReadsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze
  CAR = { "year" => 2014, "make" => "Toyota", "model" => "Corolla", "engine_liters" => 1.8, "fuel" => "Gasoline" }.freeze

  EVIDENCE = { "gearbox" => "Automatic", "speeds" => 4, "miles" => 85_000, "cost_cents" => nil, "codes_back" => [], "before" => nil, "after" => nil }.freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    install = Install.register.first
    @old = stored(install, "00000000-0000-4000-8000-000000000001", Time.utc(2026, 12, 1, 9))
    @new = stored(install, "00000000-0000-4000-8000-000000000002", Time.utc(2026, 12, 13, 9), grade: "gold", evidence: EVIDENCE)
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def stored(install, outcome_id, at, grade: nil, evidence: nil)
    install.diagnosis_outcomes.create!(outcome_id:, car: CAR, codes: [ "P0171" ], ranked: [ "vacuum_leak", "maf_sensor" ], fixed: "maf_sensor",
      result: "confirmed", proof: "scan", days_to_result: 20, grade:, evidence:, app_version: "0.5.0", platform: "ios", created_at: Time.utc(2026, 11, 20), uploaded_at: at)
  end

  def list(since: "2026-11-01T00:00:00Z", key: KEY, after_id: nil)
    get "/diagnosis_outcomes", params: { since:, after_id: }.compact, headers: { "X-Otto-Admin-Key" => key }.compact
  end

  test "the admin key lists outcomes since a time, oldest first, without the install" do
    list

    assert_response :ok
    rows = response.parsed_body.fetch("outcomes")
    assert_equal [ @old.id, @new.id ], rows.map { it["id"] }
    assert_equal({ "outcome_id" => @new.outcome_id, "car" => CAR, "codes" => [ "P0171" ], "symptom" => nil, "ranked" => [ "vacuum_leak", "maf_sensor" ],
      "fixed" => "maf_sensor", "result" => "confirmed", "proof" => "scan", "days_to_result" => 20, "grade" => "gold", "evidence" => EVIDENCE, "app_version" => "0.5.0", "platform" => "ios" },
      rows.last.except("id", "uploaded_at", "created_at"))
    assert_equal [ Time.utc(2026, 11, 20), Time.utc(2026, 12, 13, 9) ], rows.last.values_at("created_at", "uploaded_at").map { Time.iso8601(it) }
    assert_equal [ nil, nil ], rows.first.fetch_values("grade", "evidence")
    assert_nil response.parsed_body.fetch("next")
  end

  test "an open case with a symptom is listed with nothing in the fields that wait for a repair" do
    @new.update!(codes: [], symptom: "leak", fixed: nil, result: "open", proof: nil, days_to_result: nil)

    list

    assert_equal [ "leak", [], "open", nil, nil, nil ], response.parsed_body.fetch("outcomes").last.values_at("symptom", "codes", "result", "fixed", "proof", "days_to_result")
  end

  test "since leaves out older outcomes, and a full page names where the next starts" do
    list(since: "2026-12-10T00:00:00Z")
    assert_equal [ @new.id ], response.parsed_body.fetch("outcomes").map { it["id"] }

    install = Install.first
    at = Time.utc(2026, 12, 2, 9)
    DiagnosisOutcome.insert_all(Array.new(DiagnosisOutcomeReadsController::PAGE) do |n|
      { install_id: install.id, outcome_id: format("00000000-0000-4000-8001-%012d", n), car: CAR, codes: [ "P0171" ], ranked: [ "vacuum_leak" ],
        fixed: "vacuum_leak", result: "failed", days_to_result: 3, app_version: "0.5.0", platform: "android", uploaded_at: at }
    end)
    list
    first = response.parsed_body
    list(since: first.dig("next", "since"), after_id: first.dig("next", "after_id"))
    ids = (first.fetch("outcomes") + response.parsed_body.fetch("outcomes")).map { it["id"] }

    assert_equal DiagnosisOutcome.order(:uploaded_at, :id).pluck(:id), ids
  end

  test "no key, a wrong key, an install token, or an unset server key is not found" do
    [ nil, "wrong", KEY.chop ].each do |key|
      list(key:)
      assert_response :not_found, key.inspect
    end
    get "/diagnosis_outcomes", params: { since: "2026-11-01T00:00:00Z" }, headers: bearer(register)
    assert_response :not_found
    Rails.configuration.x.feedback_read_key = nil
    list
    assert_response :not_found
  end

  test "a since that is not a time is refused" do
    list(since: "yesterday")
    assert_response :bad_request
  end
end
