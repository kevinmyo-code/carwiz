require "test_helper"

class DiagnosisOutcomesTest < ActionDispatch::IntegrationTest
  include DeletionRace
  include CapturedLog

  RAW_VIN = "1HGCM82633A004352"
  OUTCOME_ID = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35"
  CAR = { year: 2014, make: "Toyota", model: "Corolla", engine_liters: 1.8, fuel: "Gasoline" }.freeze

  setup do
    travel_to Time.utc(2026, 12, 19, 12)
    @token = register
  end

  def outcome(outcome_id = OUTCOME_ID, **fields)
    {
      outcome_id:,
      car: CAR,
      codes: [ "P0171" ],
      ranked: [ "vacuum_leak", "maf_sensor", "front_oxygen_sensor" ],
      fixed: "vacuum_leak",
      result: "confirmed",
      days_to_result: 15,
      app_version: "0.5.0",
      platform: "android"
    }.merge(fields)
  end

  def upload(body = outcome, token: @token)
    post "/diagnosis_outcomes", params: body, headers: bearer(token), as: :json
  end

  def numbered(n) = format("00000000-0000-4000-8000-%012d", n)

  test "an outcome is stored with its car, codes, ranked kinds, fix, and result" do
    upload

    assert_response :created
    stored = DiagnosisOutcome.sole
    assert_equal outcome.deep_stringify_keys, stored.attributes.slice(*outcome.deep_stringify_keys.keys)
    assert_equal [ "scan", nil ], [ stored.proof, stored.symptom ]
    assert_in_delta Time.current, stored.uploaded_at, 5
  end

  test "a failed fix with no car details known is stored" do
    upload(outcome(car: CAR.transform_values { nil }, result: "failed", days_to_result: 0))

    assert_response :created
    assert_equal [ "failed", 0, nil ], [ DiagnosisOutcome.sole.result, DiagnosisOutcome.sole.days_to_result, DiagnosisOutcome.sole.car["make"] ]
  end

  test "a kind the backend has never seen is stored when it is snake case" do
    upload(outcome(ranked: [ "turbo_wastegate_2" ], fixed: "turbo_wastegate_2"))

    assert_response :created
  end

  test "the same outcome sent twice is stored once, keeps the first copy, and the repeat answers ok" do
    upload

    upload(outcome(fixed: "maf_sensor"))

    assert_response :ok
    assert_equal [ "vacuum_leak" ], DiagnosisOutcome.pluck(:fixed)
  end

  test "each install keeps its own outcome ids" do
    upload

    upload(token: register)

    assert_response :created
    assert_equal 2, DiagnosisOutcome.count
  end

  test "uploading needs a valid token" do
    post "/diagnosis_outcomes", params: outcome, as: :json
    assert_response :unauthorized
    upload(token: "not-a-real-token")
    assert_response :unauthorized
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a missing, unknown, or wrong field refuses the outcome" do
    [
      outcome.except(:fixed),
      outcome(vin: RAW_VIN),
      outcome(turns: []),
      outcome("not-a-uuid"),
      outcome(car: CAR.merge(vin: "x")),
      outcome(car: CAR.merge(codes: [ "P0171" ])),
      outcome(car: CAR.except(:fuel)),
      outcome(car: CAR.merge(year: 1700)),
      outcome(car: CAR.merge(engine_liters: 40)),
      outcome(car: CAR.merge(fuel: "coal")),
      outcome(car: "Corolla"),
      outcome(car: nil),
      outcome(codes: []),
      outcome(codes: [ "" ]),
      outcome(codes: "P0171"),
      outcome(ranked: []),
      outcome(ranked: Array.new(DiagnosisOutcomeForm::RANKED.max + 1) { "kind_#{it}" }),
      outcome(ranked: [ "vacuum_leak", "vacuum_leak" ]),
      outcome(ranked: [ "Vacuum Leak" ]),
      outcome(fixed: "vacuum-leak"),
      outcome(fixed: "_leak"),
      outcome(fixed: "a" * (DiagnosisOutcomeForm::KIND_CHARS + 1)),
      outcome(fixed: nil),
      outcome(result: "fixed"),
      outcome(days_to_result: -1),
      outcome(days_to_result: 1.5),
      outcome(days_to_result: DiagnosisOutcomeForm::LONGEST_DAYS + 1),
      outcome(app_version: ""),
      outcome(platform: "web")
    ].each do |bad|
      upload(bad)

      assert_response :bad_request, bad.inspect
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a VIN in the car or the codes refuses the outcome" do
    [ outcome(car: CAR.merge(model: "Corolla #{RAW_VIN}")), outcome(codes: [ RAW_VIN ]) ].each do |body|
      upload(body)
      assert_response :bad_request
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "an install may upload 20 outcomes a day, the 21st is refused until the next UTC day, and a repeat still answers ok" do
    20.times { upload(outcome(numbered(it))) }
    assert_response :created

    upload(outcome(numbered(20)))

    assert_response :too_many_requests
    assert_equal({ "outcomes_today" => 20, "daily_outcome_limit" => 20 }, response.parsed_body)
    upload(outcome(numbered(0)))
    assert_response :ok

    travel_to Time.utc(2026, 12, 20, 0, 1)
    upload(outcome(numbered(20)))
    assert_response :created
  end

  test "Delete my data deletes the install's outcomes and leaves another install's" do
    upload
    other = register
    upload(token: other)

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal [ Install.authenticate(other).id ], DiagnosisOutcome.pluck(:install_id)
  end

  test "an upload whose install is deleted before it writes gets unauthorized and leaves no row" do
    deleted_after_authentication { upload }

    assert_response :unauthorized
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a raw VIN stays out of the request log, stored or refused" do
    log = capture_log do
      upload(outcome(codes: [ RAW_VIN ]))
      upload(outcome(car: CAR.merge(make: RAW_VIN)))
    end

    assert_equal 0, DiagnosisOutcome.count
    refute_includes log, RAW_VIN
  end
end
