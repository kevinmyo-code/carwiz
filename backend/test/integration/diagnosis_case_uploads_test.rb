require "test_helper"

class DiagnosisCaseUploadsTest < ActionDispatch::IntegrationTest
  include DeletionRace
  include CapturedLog

  RAW_VIN = "1HGCM82633A004352"
  OUTCOME_ID = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35"
  CAR = { year: 2006, make: "BMW", model: "330i", engine_liters: 3.0, fuel: "Gasoline" }.freeze
  OPEN = { result: "open", fixed: nil, proof: nil, days_to_result: nil }.freeze
  FIXED = { result: "fixed", fixed: "ignition_coil", proof: nil, days_to_result: nil }.freeze
  DRIVER_SAYS_FIXED = FIXED.merge(proof: "driver").freeze
  CONFIRMED = { result: "confirmed", fixed: "ignition_coil", proof: "scan", days_to_result: 15 }.freeze
  FAILED = { result: "failed", fixed: "ignition_coil", proof: "driver", days_to_result: 0 }.freeze
  LEAK = { codes: [], symptom: "leak" }.freeze

  setup do
    travel_to Time.utc(2026, 12, 19, 12)
    @token = register
  end

  def kase(**fields)
    { car: CAR, codes: [ "P0301" ], symptom: nil, ranked: [ "ignition_coil", "spark_plugs" ], **OPEN, app_version: "0.9.0", platform: "android" }.merge(fields)
  end

  def upload(body = kase, outcome_id: OUTCOME_ID, token: @token)
    put "/diagnosis_outcomes/#{outcome_id}", params: body, headers: bearer(token), as: :json
  end

  def numbered(n) = format("00000000-0000-4000-8000-%012d", n)

  def stored = DiagnosisOutcome.sole.attributes.deep_symbolize_keys.slice(*kase.keys)

  test "every legal stage is stored as sent, with codes or with a symptom" do
    [ OPEN, FIXED, DRIVER_SAYS_FIXED, CONFIRMED, CONFIRMED.merge(proof: "driver"), FAILED, FAILED.merge(proof: "scan") ].product([ {}, LEAK ]).each do |stage, problem|
      DiagnosisOutcome.delete_all
      body = kase(**stage, **problem)

      upload(body)

      assert_response :created, body.inspect
      assert_equal body, stored
    end
  end

  test "a replacement updates the case, moves its upload time, and keeps when it was first seen" do
    upload
    travel_to Time.utc(2027, 1, 5, 9)

    upload(kase(**CONFIRMED, app_version: "0.9.1"))

    assert_response :ok
    assert_equal kase(**CONFIRMED, app_version: "0.9.1"), stored
    assert_equal [ Time.utc(2026, 12, 19, 12), Time.utc(2027, 1, 5, 9) ], DiagnosisOutcome.pick(:created_at, :uploaded_at)
  end

  test "each grade is stored, and a replacement without one clears it" do
    %w[gold silver bronze set_aside].each do |grade|
      upload(kase(**CONFIRMED, grade:))

      assert_includes 200..201, response.status, grade
      assert_equal grade, DiagnosisOutcome.sole.grade
    end

    upload(kase(**CONFIRMED))

    assert_response :ok
    assert_nil DiagnosisOutcome.sole.grade
  end

  test "a confirmed case can be reopened" do
    upload(kase(**CONFIRMED))

    upload

    assert_response :ok
    assert_equal kase, stored
  end

  test "a case that an older app version posted is replaced" do
    judged = kase(**CONFIRMED).except(:symptom, :proof).merge(outcome_id: OUTCOME_ID)
    post "/diagnosis_outcomes", params: judged, headers: bearer(@token), as: :json
    assert_equal "scan", DiagnosisOutcome.sole.proof

    upload(kase(**FAILED))

    assert_response :ok
    assert_equal kase(**FAILED), stored
  end

  test "20 new cases a day are stored, the 21st is refused until the next UTC day, and a replacement is never limited" do
    20.times { upload(outcome_id: numbered(it)) }
    assert_response :created

    upload(outcome_id: numbered(20))
    assert_response :too_many_requests
    assert_equal({ "outcomes_today" => 20, "daily_outcome_limit" => 20 }, response.parsed_body)

    upload(kase(**CONFIRMED), outcome_id: numbered(0))
    assert_response :ok
    assert_equal "confirmed", DiagnosisOutcome.find_by!(outcome_id: numbered(0)).result

    travel_to Time.utc(2026, 12, 20, 0, 1)
    20.times { upload(kase(**FIXED), outcome_id: numbered(it)) }
    assert_response :ok
    upload(outcome_id: numbered(20))
    assert_response :created
  end

  test "another install with the same outcome id keeps its own case" do
    upload
    other = register

    upload(kase(**CONFIRMED), token: other)

    assert_response :created
    assert_equal %w[confirmed open], DiagnosisOutcome.pluck(:result).sort
  end

  test "a combination that the result does not allow is refused" do
    [
      OPEN.merge(fixed: "ignition_coil"), OPEN.merge(proof: "scan"), OPEN.merge(proof: "driver"), OPEN.merge(days_to_result: 0),
      FIXED.merge(fixed: nil), FIXED.merge(proof: "scan"), FIXED.merge(days_to_result: 3), DRIVER_SAYS_FIXED.merge(fixed: nil), DRIVER_SAYS_FIXED.merge(days_to_result: 3),
      *[ CONFIRMED, FAILED ].flat_map { [ it.merge(fixed: nil), it.merge(proof: nil), it.merge(days_to_result: nil) ] },
      { codes: [] }, { codes: [ "P0301" ], symptom: "leak" }
    ].each do |fields|
      upload(kase(**fields))

      assert_response :bad_request, fields.inspect
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a missing, unknown, or wrong field refuses the case" do
    [
      *kase.keys.map { kase.except(it) },
      kase(outcome_id: OUTCOME_ID),
      kase(vin: RAW_VIN),
      kase(car: nil),
      kase(car: CAR.except(:fuel)),
      kase(codes: nil),
      kase(codes: Array.new(101) { "P0301" }),
      kase(**LEAK, symptom: "Oil leak"),
      kase(**LEAK, symptom: "a" * 41),
      kase(**LEAK, symptom: 7),
      kase(ranked: []),
      kase(result: "solved"),
      kase(result: nil),
      kase(result: [ "open" ]),
      kase(**CONFIRMED, fixed: "Ignition coil"),
      kase(**CONFIRMED, proof: "shop"),
      kase(**CONFIRMED, days_to_result: -1),
      kase(**CONFIRMED, days_to_result: 1.5),
      kase(platform: "web"),
      *[ "platinum", "Gold", nil, 1, [ "gold" ] ].map { kase(**CONFIRMED, grade: it) }
    ].each do |bad|
      upload(bad)

      assert_response :bad_request, bad.inspect
    end
    [ "not-a-uuid", "7f3c2a10.json" ].each do |outcome_id|
      upload(outcome_id:)
      assert_response :bad_request, outcome_id
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a refused replacement leaves the stored case as it was" do
    upload

    upload(kase(**CONFIRMED, proof: nil))

    assert_response :bad_request
    assert_equal kase, stored
  end

  test "a VIN in the car or the codes refuses the case and stays out of the request log" do
    log = capture_log do
      [ kase(car: CAR.merge(model: "330i #{RAW_VIN}")), kase(codes: [ RAW_VIN ]) ].each do |body|
        upload(body)
        assert_response :bad_request
      end
    end

    assert_equal 0, DiagnosisOutcome.count
    refute_includes log, RAW_VIN
  end

  test "the log says what happened to the case and holds neither the car nor the problem" do
    log = capture_log do
      upload
      upload(kase(**LEAK))
    end

    assert_match(/diagnosis_outcome stored/, log)
    assert_match(/diagnosis_outcome replaced/, log)
    %w[330i P0301 leak].each { |detail| refute_includes log, detail }
  end

  test "uploading needs a valid token" do
    put "/diagnosis_outcomes/#{OUTCOME_ID}", params: kase, as: :json
    assert_response :unauthorized
    upload(token: "not-a-real-token")
    assert_response :unauthorized
    assert_equal 0, DiagnosisOutcome.count
  end

  test "Delete my data deletes the install's cases and leaves another install's" do
    upload
    upload(kase(**LEAK), outcome_id: numbered(1))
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
end
