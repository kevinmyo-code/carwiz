require "test_helper"

class DiagnosisScoreboardTest < ActionDispatch::IntegrationTest
  include RepairCaseRows

  KEY = "test-admin-key-0123456789abcdef".freeze
  SCORE_CASES = JSON.parse(Rails.root.join("../tools/evals/score_cases.json").read).freeze
  BMW = { "year" => 2006, "make" => "BMW", "model" => "330i", "engine_liters" => 3.0, "fuel" => "Gasoline" }.freeze
  NO_CAR = BMW.transform_values { nil }.freeze
  SCORES = {
    "right" => { "right" => 1, "decided" => 1 },
    "wrong" => { "right" => 0, "decided" => 1 },
    "left_out" => { "right" => 0, "decided" => 0 },
    "undecided" => { "right" => 0, "decided" => 0 },
    "waiting" => { "right" => 0, "decided" => 0 }
  }.freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    travel_to Time.utc(2027, 9, 1, 15)
    @phone = Install.register.first
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def keep(install = @phone, at: Time.current, uploaded_at: at, **fields)
    install.diagnosis_outcomes.create!({ outcome_id: SecureRandom.uuid, car: BMW, codes: [ "P0301" ], ranked: [ "ignition_coil", "spark_plugs" ], fixed: "ignition_coil",
      result: "confirmed", proof: "scan", days_to_result: 15, app_version: "0.9.0", platform: "android", created_at: at, uploaded_at: }.merge(fields))
  end

  def keep_open(*, **) = keep(*, result: "open", fixed: nil, proof: nil, days_to_result: nil, **)

  def diagnoses
    get "/admin/metrics", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body.fetch("diagnoses")
  end

  def open_cases
    get "/admin/open_cases", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body.fetch("open_cases")
  end

  def wrong_guesses
    get "/admin/wrong_guesses", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body.fetch("wrong_guesses")
  end

  SCORE_CASES.each do |score_case|
    test "scores the shared case: #{score_case["name"]}" do
      keep(**score_case.slice("codes", "symptom", "ranked", "result", "fixed", "proof", "grade").symbolize_keys)

      board = diagnoses

      assert_equal SCORES.values_at(*score_case.values_at("first_guess", "top_three")), board.values_at("first_guess", "top_three")
      assert_equal score_case["first_guess"] == "waiting" ? 1 : 0, board["waiting"]
      assert_equal score_case["first_guess"] == "left_out" ? 1 : 0, board["left_out"].values.sum
    end
  end

  test "no outcomes yet is nothing decided, and a rate is quotable from 30" do
    none = { "right" => 0, "decided" => 0 }

    assert_equal({ "first_guess" => none, "top_three" => none, "left_out" => { "bronze" => 0, "set_aside" => 0 }, "by_car" => [], "by_problem" => [], "by_version" => [], "waiting" => 0, "quotable_at" => 30 }, diagnoses)
  end

  test "only gold and silver count, and the results left out are counted by grade" do
    keep(grade: "gold")
    keep(grade: "silver", fixed: "spark_plugs")
    keep(grade: "bronze")
    keep(proof: "driver")
    keep(grade: "set_aside")
    keep_open

    board = diagnoses

    assert_equal [ { "right" => 1, "decided" => 2 }, { "bronze" => 2, "set_aside" => 1 } ], board.values_at("first_guess", "left_out")
    assert_equal [ { "name" => "2006 BMW 330i", "right" => 1, "decided" => 2 } ], board["by_car"]
  end

  test "scores show by car and by problem, the most decided first, and a case with codes in two families counts in each" do
    keep
    keep(codes: [ "P0301", "P0302", "P0171" ], fixed: "spark_plugs")
    keep(car: NO_CAR, codes: [], symptom: "leak", ranked: [ "valve_cover_gasket" ], fixed: "valve_cover_gasket")
    keep(car: BMW.merge("model" => nil), codes: [ "p0420" ], result: "failed")
    keep_open(car: BMW.merge("model" => "X5"), codes: [ "P0700" ])

    board = diagnoses

    assert_equal({ "right" => 2, "decided" => 4 }, board["first_guess"])
    assert_equal({ "right" => 3, "decided" => 3 }, board["top_three"])
    assert_equal [ [ "2006 BMW 330i", 1, 2 ], [ "2006 BMW", 0, 1 ], [ "Unknown car", 1, 1 ] ], board["by_car"].map { it.values_at("name", "right", "decided") }
    assert_equal [ [ "P03", 1, 2 ], [ "P01", 0, 1 ], [ "P04", 0, 1 ], [ "leak", 1, 1 ] ], board["by_problem"].map { it.values_at("name", "right", "decided") }
  end

  test "open cases list the oldest first with what each one waits for, and name no install" do
    keep(at: Time.utc(2027, 8, 23, 9), codes: [], symptom: "leak", ranked: [ "valve_cover_gasket" ], fixed: "valve_cover_gasket", result: "fixed", proof: "driver", days_to_result: nil)
    keep_open(at: Time.utc(2027, 8, 14, 23), uploaded_at: Time.utc(2027, 8, 31))
    keep

    assert_equal [
      { "car" => "2006 BMW 330i", "codes" => [ "P0301" ], "symptom" => nil, "first_guess" => "ignition_coil", "result" => "open", "fixed" => nil,
        "driver_says_fixed" => false, "grade" => nil, "opened_on" => "2027-08-14", "days_open" => 18 },
      { "car" => "2006 BMW 330i", "codes" => [], "symptom" => "leak", "first_guess" => "valve_cover_gasket", "result" => "fixed", "fixed" => "valve_cover_gasket",
        "driver_says_fixed" => true, "grade" => "bronze", "opened_on" => "2027-08-23", "days_open" => 9 }
    ], open_cases
    assert_equal "no-store", response.headers["Cache-Control"]
    refute_includes response.body, @phone.id.first(8)
  end

  test "an open case leaves the list 90 days after its last upload, and a judged one still counts" do
    keep_open(at: 200.days.ago, uploaded_at: 89.days.ago)
    keep_open(at: 91.days.ago)
    keep(at: 200.days.ago)

    assert_equal [ 200 ], open_cases.map { it["days_open"] }
    assert_equal [ { "right" => 1, "decided" => 1 }, 1 ], diagnoses.values_at("first_guess", "waiting")
  end

  test "scores show by the version of Otto that guessed, the newest version first, and leave out a case that names none" do
    keep(guess_version: "0.1.9")
    keep(guess_version: "0.1.10", fixed: "spark_plugs")
    2.times { keep(guess_version: "0.1.10") }
    keep(guess_version: "0.1.11", proof: "driver")
    keep

    assert_equal [ [ "0.1.10", 2, 3 ], [ "0.1.9", 1, 1 ] ], diagnoses["by_version"].map { it.values_at("name", "right", "decided") }
  end

  test "wrong guesses list the newest first with the version and the text of the call, and record the read" do
    text = keep_text
    keep(uploaded_at: 1.day.ago, fixed: "spark_plugs", guess_version: "0.1.166", call_transcript_id: text.id)
    keep(codes: [], symptom: "leak", ranked: [ "valve_cover_gasket" ], fixed: "valve_cover_gasket", result: "failed")
    keep
    keep(proof: "driver", fixed: "spark_plugs")
    keep_open

    assert_equal [
      { "car" => "2006 BMW 330i", "codes" => [], "symptom" => "leak", "first_guess" => "valve_cover_gasket", "result" => "failed", "fixed" => "valve_cover_gasket", "guess_version" => nil, "transcript_id" => nil },
      { "car" => "2006 BMW 330i", "codes" => [ "P0301" ], "symptom" => nil, "first_guess" => "ignition_coil", "result" => "confirmed", "fixed" => "spark_plugs", "guess_version" => "0.1.166", "transcript_id" => text.id }
    ], wrong_guesses
    assert_equal "no-store", response.headers["Cache-Control"]
    refute_includes response.body, @phone.id.first(8)
    assert_equal [ [ "diagnosis_outcomes", 1, 2 ] ], DataRead.pluck(:dataset, :reads, :rows)
  end

  test "the list of wrong guesses is cut at its limit, and keeps the newest" do
    oldest = keep(uploaded_at: 2.days.ago, fixed: "spark_plugs", guess_version: "0.0.1")
    DiagnosisScoreboard::WRONG_GUESSES_LISTED.times { keep(fixed: "spark_plugs") }

    listed = wrong_guesses

    assert_equal DiagnosisScoreboard::WRONG_GUESSES_LISTED, listed.size
    refute_includes listed.pluck("guess_version"), oldest.guess_version
  end

  test "a case that was first sent before the policy named the call and the version is in neither list" do
    text = keep_text
    [ Time.utc(2026, 12, 23, 23, 59, 59), Time.utc(2026, 12, 24) ].each_with_index do |at, n|
      keep(at:, uploaded_at: Time.current, fixed: "spark_plugs", guess_version: "0.1.#{n}", call_transcript_id: text.id)
    end

    assert_equal [ [ "0.1.1" ], [ "0.1.1" ] ], [ wrong_guesses.pluck("guess_version"), diagnoses["by_version"].pluck("name") ]
  end

  test "a make is one car however it is written, and a case with no readable code counts under unknown" do
    keep
    keep(car: BMW.merge("make" => " bmw "), codes: [ "p0301", "P0301" ])
    keep(codes: [ "<script>" ])
    keep_open(codes: [ "<script>" ])

    board = diagnoses

    assert_equal [ { "name" => "2006 BMW 330i", "right" => 3, "decided" => 3 } ], board["by_car"]
    assert_equal [ { "name" => "P03", "right" => 2, "decided" => 2 }, { "name" => "unknown", "right" => 1, "decided" => 1 } ], board["by_problem"]
    assert_equal [ [ [], nil ] ], open_cases.map { it.values_at("codes", "symptom") }
  end

  test "a case counts by code and by car only as the privacy policy said when it was sent" do
    keep(at: Time.utc(2026, 12, 19, 15))
    keep(at: Time.utc(2026, 12, 20))
    keep_open(at: Time.utc(2026, 12, 20), uploaded_at: Time.current)
    keep(at: Time.utc(2026, 12, 23), fixed: "spark_plugs")

    board = diagnoses

    assert_equal [ { "right" => 1, "decided" => 2 }, [ [ "P03", 1, 2 ] ] ], [ board["first_guess"], board["by_problem"].map(&:values) ]
    assert_equal [ [ [ "2006 BMW 330i", 0, 1 ] ], 0 ], [ board["by_car"].map(&:values), board["waiting"] ]
    assert_empty open_cases
  end

  test "one diagnosis that two phones sent counts once" do
    first = keep
    keep_open(Install.register.first, outcome_id: first.outcome_id, at: 1.minute.from_now)

    assert_equal [ { "right" => 1, "decided" => 1 }, 0 ], diagnoses.values_at("first_guess", "waiting")
  end

  test "test devices stay out of the scores and the open cases" do
    %i[test_lab likely_test_lab].each do |device|
      robot = Install.register(device:).first
      keep(robot, fixed: "spark_plugs", guess_version: "0.1.1")
      robot.diagnosis_outcomes.create!(DiagnosisOutcome.last.attributes.except("id").merge("outcome_id" => SecureRandom.uuid, "result" => "open", "fixed" => nil, "proof" => nil))
    end
    keep(fixed: "spark_plugs")

    assert_equal [ { "right" => 0, "decided" => 1 }, [], 0 ], diagnoses.values_at("first_guess", "by_version", "waiting")
    assert_equal 1, wrong_guesses.size
    assert_empty open_cases
  end
end
