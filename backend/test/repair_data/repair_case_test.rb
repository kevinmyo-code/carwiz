require "test_helper"

class RepairCaseTest < ActiveSupport::TestCase
  include RepairCaseRows

  READINGS = { "CoolantTemperature" => { "low" => 71.0, "middle" => 90.0, "high" => 97.0, "samples" => 212 } }.freeze
  UNREAD = { "stored" => nil, "pending" => nil, "permanent" => nil, "freeze_frame" => nil, "outside_c" => nil, "pressure_kpa" => nil, "readings" => nil }.freeze
  EVIDENCE = { "gearbox" => "Manual", "speeds" => 6, "miles" => 145_000, "cost_cents" => 18_500, "codes_back" => [], "before" => nil, "after" => nil }.freeze

  def clean(**) = RepairCase.new(RepairCases.kept.find(keep_case(**).id)).to_h.deep_stringify_keys

  def before(**fields) = EVIDENCE.merge("before" => UNREAD.merge(fields.stringify_keys))

  test "a case without evidence holds null for all that the evidence would say" do
    row = clean

    assert_equal [ nil ] * 5, row.values_at("cost_cents", "codes_back", "before", "after", "symptom")
    assert_equal({ "year" => 2006, "make" => "BMW", "model" => "330i", "model_key" => "330I", "engine_liters" => 3.0, "fuel" => "Gasoline", "gearbox" => nil, "speeds" => nil, "miles" => nil }, row["car"])
    assert_equal 0, row["codes_dropped"]
  end

  test "a case names the version that guessed and the text of its call only when the policy named that use at both sends" do
    text = keep_text.id
    linked = { call_transcript_id: text, guess_version: "0.8.0" }

    assert_equal [ "0.8.0", text ], clean(**linked).values_at("guess_version", "transcript_id")
    assert_equal [ nil, nil ], clean(**linked, sent: Time.utc(2026, 12, 23), last_sent: SENT).values_at("guess_version", "transcript_id")
    assert_equal [ nil, nil ], clean.values_at("guess_version", "transcript_id")
  end

  test "the car has one make name, a tidy model, and one decimal of engine size" do
    car = clean(car: CAR.merge("make" => "mercedes  benz", "model" => "  C 300   4Matic ", "engine_liters" => 1.984))["car"]

    assert_equal [ "MERCEDES-BENZ", "C 300 4Matic", "C3004MATIC", 2.0 ], car.values_at("make", "model", "model_key", "engine_liters")
    assert_equal [ 3.0, Float ], clean(car: CAR.merge("engine_liters" => 3)).dig("car", "engine_liters").then { [ it, it.class ] }
  end

  test "an empty or unknown make and model are null" do
    [ "", "  ", nil ].each do |blank|
      assert_equal [ nil, nil, nil ], clean(car: CAR.merge("make" => blank, "model" => blank))["car"].values_at("make", "model", "model_key"), blank.inspect
    end
    assert_equal [ nil ], clean(car: CAR.transform_values { nil })["car"].values.uniq
  end

  test "codes are upper case, sorted, and once each, and text that is no code is dropped and counted" do
    row = clean(codes: [ "p0302", "P0301", "P0302", "<script>", "P0301\n", "P4301", "X0301" ])

    assert_equal [ [ "P0301", "P0302" ], 4 ], row.values_at("codes", "codes_dropped")
    assert_equal [ [], 1 ], clean(codes: [ "P03" ]).values_at("codes", "codes_dropped")
  end

  test "null stays not read and an empty list stays read and empty, in every list of codes" do
    row = clean(evidence: before(stored: [ "p0301", "bad" ], pending: []).merge("codes_back" => [ "nope" ]))

    assert_equal [ [ "P0301" ], [], nil ], row["before"].values_at("stored", "pending", "permanent")
    assert_equal [ [], nil, 2 ], row.values_at("codes_back", "after", "codes_dropped")
  end

  test "a freeze frame keeps its values and a clean code, or is null as a whole" do
    kept = clean(evidence: before(freeze_frame: { "code" => "p0301", "values" => { "EngineSpeed" => 780.0 } }))
    dropped = clean(evidence: before(freeze_frame: { "code" => "P0", "values" => { "EngineSpeed" => 780.0 } }))

    assert_equal [ { "code" => "P0301", "values" => { "EngineSpeed" => 780.0 } }, 0 ], [ kept.dig("before", "freeze_frame"), kept["codes_dropped"] ]
    assert_equal [ nil, 1 ], [ dropped.dig("before", "freeze_frame"), dropped["codes_dropped"] ]
  end

  test "the readings pass through as they were sent" do
    evidence = before(readings: READINGS, outside_c: 4.0, pressure_kpa: 99.0).merge("after" => UNREAD.merge("readings" => {}))
    row = clean(evidence:)

    assert_equal UNREAD.merge("readings" => READINGS, "outside_c" => 4.0, "pressure_kpa" => 99.0), row["before"]
    assert_equal UNREAD.merge("readings" => {}), row["after"]
  end

  test "the grade is the earned one, and the permission names both wordings" do
    assert_equal %w[silver bronze gold], [ {}, { proof: "driver" }, { grade: "gold" } ].map { clean(**it)["grade"] }
    assert_equal({ "first_sent_under" => 1, "last_sent_under" => 3, "allows" => [ "score_by_code" ] }, clean(sent: Time.utc(2026, 12, 20), last_sent: Time.utc(2026, 12, 23))["permission"])
    assert_equal({ "first_sent_under" => nil, "last_sent_under" => 3, "allows" => [] }, clean(sent: Time.utc(2026, 12, 1), last_sent: Time.utc(2026, 12, 23))["permission"])
  end
end
