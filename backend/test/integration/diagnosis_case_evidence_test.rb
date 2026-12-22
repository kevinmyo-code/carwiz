require "test_helper"

class DiagnosisCaseEvidenceTest < ActionDispatch::IntegrationTest
  include CapturedLog

  RAW_VIN = "1HGCM82633A004352"
  OUTCOME_ID = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35"
  SUMMARY = { low: -3.1, middle: 12.5, high: 21.9, samples: 840 }.freeze
  BEFORE = {
    stored: [ "P0171" ], pending: [], permanent: nil, freeze_frame: { code: "P0171", values: { EngineSpeed: 812.5, CoolantTemperature: 92 } },
    outside_c: -4.0, pressure_kpa: 101, readings: { LongTermFuelTrimBank1: SUMMARY }
  }.freeze
  AFTER = { stored: [], pending: [], permanent: [ "P0171" ], freeze_frame: nil, outside_c: nil, pressure_kpa: nil, readings: nil }.freeze
  EVIDENCE = { gearbox: "Automatic", speeds: 6, miles: 85_000, cost_cents: 12_550, codes_back: [], before: BEFORE, after: AFTER }.freeze

  setup do
    travel_to Time.utc(2026, 12, 22, 12)
    @token = register
  end

  def kase(**fields)
    { car: { year: 2014, make: "Toyota", model: "Corolla", engine_liters: 1.8, fuel: "Gasoline" }, codes: [ "P0171" ], symptom: nil,
      ranked: [ "maf_sensor" ], result: "confirmed", fixed: "maf_sensor", proof: "scan", days_to_result: 15, app_version: "0.9.0", platform: "android" }.merge(fields)
  end

  def upload(body)
    put "/diagnosis_outcomes/#{OUTCOME_ID}", params: body, headers: bearer(@token), as: :json
  end

  def before(**fields) = EVIDENCE.merge(before: BEFORE.merge(fields))

  def reading(**fields) = before(readings: { EngineLoad: SUMMARY.merge(fields) })

  test "the evidence is stored as sent" do
    upload(kase(evidence: EVIDENCE))

    assert_response :created
    assert_equal EVIDENCE.deep_stringify_keys, DiagnosisOutcome.sole.evidence
  end

  test "evidence in which nothing is known is stored as sent" do
    unknown = EVIDENCE.transform_values { nil }.merge(codes_back: [])

    [ unknown, unknown.merge(before: BEFORE.transform_values { nil }) ].each do |evidence|
      upload(kase(evidence:))

      assert_includes 200..201, response.status
      assert_equal evidence.deep_stringify_keys, DiagnosisOutcome.sole.evidence
    end
  end

  test "a case without evidence is stored without it, and as a replacement it clears the older evidence" do
    upload(kase)
    assert_response :created
    assert_nil DiagnosisOutcome.sole.evidence

    upload(kase(evidence: EVIDENCE))
    upload(kase)

    assert_response :ok
    assert_nil DiagnosisOutcome.sole.evidence
  end

  test "evidence that breaks a rule refuses the case" do
    [
      nil, [], "evidence",
      *EVIDENCE.keys.map { EVIDENCE.except(it) },
      EVIDENCE.merge(note: "Bob fixed it"), EVIDENCE.merge(codes_back: nil),
      EVIDENCE.merge(gearbox: "Tiptronic"), EVIDENCE.merge(speeds: 0), EVIDENCE.merge(speeds: 6.0), EVIDENCE.merge(speeds: 21),
      EVIDENCE.merge(miles: 85_001), EVIDENCE.merge(miles: -5_000), EVIDENCE.merge(miles: 85_000.0), EVIDENCE.merge(miles: 10**12),
      EVIDENCE.merge(cost_cents: -1), EVIDENCE.merge(cost_cents: 125.5), EVIDENCE.merge(cost_cents: 100_000_000),
      EVIDENCE.merge(codes_back: [ 171 ]), EVIDENCE.merge(codes_back: Array.new(101) { "P0171" }),
      *BEFORE.keys.map { EVIDENCE.merge(before: BEFORE.except(it)) },
      before(at: "2026-12-22"), before(stored: "P0171"), before(pending: [ "" ]), before(permanent: [ "P" * 21 ]),
      before(outside_c: "cold"), before(outside_c: 216), before(outside_c: -61), before(pressure_kpa: 256), before(pressure_kpa: -1),
      before(freeze_frame: { code: "P0171" }), before(freeze_frame: { code: nil, values: {} }), before(freeze_frame: { code: "P0171", values: {}, at: 1 }),
      before(freeze_frame: { code: "P0171", values: { EngineSpeed: nil } }), before(freeze_frame: { code: "P0171", values: { "engine speed": 1 } }),
      before(readings: []), before(readings: { ("A" * 41) => SUMMARY }), before(readings: (1..61).to_h { [ "Reading#{it}", SUMMARY ] }),
      before(readings: { EngineLoad: SUMMARY.except(:samples) }), reading(at: 1), reading(samples: 0), reading(samples: 1.5), reading(samples: 1_000_001),
      reading(low: nil), reading(low: "1"), reading(high: 100_001), reading(low: 13), reading(high: 12)
    ].each do |evidence|
      upload(kase(evidence:))

      assert_response :bad_request, evidence.inspect
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a number too big for a float is refused" do
    [ "1e999", "-1e999", "NaN" ].each do |number|
      put "/diagnosis_outcomes/#{OUTCOME_ID}", params: kase(evidence: before(outside_c: 7.25)).to_json.sub("7.25", number), headers: bearer(@token).merge("Content-Type" => "application/json")

      assert_response :bad_request, number
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "a VIN anywhere in the evidence refuses the case and stays out of the request log" do
    log = capture_log do
      [ EVIDENCE.merge(codes_back: [ RAW_VIN ]), before(stored: [ RAW_VIN ]), before(freeze_frame: { code: RAW_VIN, values: {} }), before(readings: { "WVWZZZ1KZAW000001" => SUMMARY }) ].each do |evidence|
        upload(kase(evidence:))
        assert_response :bad_request, evidence.inspect
      end
    end

    assert_equal 0, DiagnosisOutcome.count
    refute_includes log, RAW_VIN
  end

  test "no reading name that the app sends looks like a VIN" do
    source = Rails.root.join("../shared/obd/src/commonMain/kotlin/app/otto/obd/LivePid.kt").read
    names = source.scan(/^    ([A-Z]\w+)\(0x/).flatten
    assert_operator names.size, :>, 30

    upload(kase(evidence: before(readings: names.to_h { [ it, SUMMARY ] })))

    assert_response :created
    assert_equal names.sort, DiagnosisOutcome.sole.evidence.dig("before", "readings").keys.sort
  end

  test "the route of older app versions still refuses evidence" do
    judged = kase(evidence: EVIDENCE).except(:symptom, :proof).merge(outcome_id: OUTCOME_ID)

    post "/diagnosis_outcomes", params: judged, headers: bearer(@token), as: :json

    assert_response :bad_request
    assert_equal 0, DiagnosisOutcome.count
  end

  test "the request log holds none of the evidence" do
    log = capture_log { upload(kase(evidence: EVIDENCE)) }

    assert_match(/diagnosis_outcome stored/, log)
    %w[Automatic 85000 12550 LongTermFuelTrimBank1].each { refute_includes log, it }
  end
end
