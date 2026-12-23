require "test_helper"

class RepairDataSummaryTest < ActionDispatch::IntegrationTest
  include RepairCaseRows

  KEY = "test-admin-key-0123456789abcdef".freeze
  OPEN = { result: "open", fixed: nil, proof: nil, days_to_result: nil }.freeze
  READINGS = { "EngineLoad" => { "low" => 20.0, "middle" => 35.0, "high" => 80.0, "samples" => 90 } }.freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def summary
    get "/admin/metrics", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body.fetch("repair_data")
  end

  def readings(before, after) = { evidence: { "before" => before && { "readings" => before }, "after" => after && { "readings" => after } } }

  test "each case is counted once, by its grade or as waiting, whatever it allows" do
    keep_case(grade: "gold")
    2.times { keep_case }
    keep_case(proof: "driver", sent: Time.utc(2026, 12, 1))
    keep_case(grade: "set_aside")
    waiting = keep_case(**OPEN)
    keep_case(Install.register.first, outcome_id: waiting.outcome_id, **OPEN)
    keep_case(result: "fixed", proof: "driver", days_to_result: nil, grade: "bronze")
    keep_case(Install.register(device: :test_lab).first)

    assert_equal [ 7, { "gold" => 1, "silver" => 2, "bronze" => 1, "set_aside" => 1 }, 2 ], summary.values_at("cases", "grades", "waiting")
  end

  test "a case counts for its readings only when it holds some from both times" do
    [ [ READINGS, READINGS ], [ READINGS, {} ], [ READINGS, nil ], [ nil, READINGS ], [ nil, nil ] ].each { keep_case(**readings(*it)) }
    keep_case

    assert_equal 1, summary["readings_before_and_after"]
  end

  test "each use comes in plain words with the number of cases that allow it" do
    keep_case(sent: Time.utc(2026, 12, 20))
    keep_case(sent: Time.utc(2026, 12, 22, 7))
    keep_case(sent: Time.utc(2026, 12, 22, 9))
    keep_case

    uses = summary["uses"]

    assert_equal({ "score_by_code" => 4, "score_by_car" => 3, "check_guesses" => 1, "learn_repairs" => 2, "answer_owners" => 1, "train_model" => 0, "share_outside" => 0, "keep_long_term" => 0 },
      uses.to_h { it.values_at("use", "cases") })
    assert_equal SharingTerms::USES.values, uses.pluck("words")
  end

  test "with no cases every count is 0" do
    empty = summary

    assert_equal [ 0, [ 0 ], 0, 0 ], [ empty["cases"], empty["grades"].values.uniq, empty["waiting"], empty["readings_before_and_after"] ]
    assert_equal [ 0 ], empty["uses"].pluck("cases").uniq
  end
end
