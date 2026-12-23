require "test_helper"

class RepairCasesReadTest < ActionDispatch::IntegrationTest
  include RepairCaseRows

  KEY = "test-admin-key-0123456789abcdef".freeze
  PAGE_AND_A_HALF = RepairCasesController::PAGE * 3 / 2

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    travel_to Time.utc(2027, 3, 1)
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def ask(use: "learn_repairs", since: "2026-12-01T00:00:00Z", key: KEY, **page)
    get "/repair_cases", params: { use:, since:, **page }.compact, headers: { "X-Otto-Admin-Key" => key }.compact
    response.parsed_body
  end

  def case_ids(answer) = answer.fetch("cases").pluck("case_id")

  test "a use gets the clean cases that allow it, the last sent at the end, and the number of the others" do
    later = keep_case(last_sent: SENT + 1.day)
    sooner = keep_case
    keep_case(sent: Time.utc(2026, 12, 20))

    answer = ask

    assert_response :ok
    assert_equal [ "learn_repairs", 1, nil ], answer.values_at("use", "without_permission", "next")
    assert_equal [ sooner.outcome_id, later.outcome_id ], case_ids(answer)
    assert_equal RepairCase.new(RepairCases.kept.find(sooner.id)).to_h.as_json, answer.fetch("cases").first
    assert_equal [ 1, 2, 3, 4 ], answer.fetch("wordings").pluck("number")
    assert_equal %w[number from text uses], answer.dig("wordings", 0).keys
    assert_equal "2026-12-19T22:29:18Z", answer.dig("wordings", 0, "from")
    refute_includes response.body, @phone.id
  end

  test "a use that no wording allows gets no case, and every case is counted as without permission" do
    2.times { keep_case }

    %w[train_model share_outside keep_long_term].each do |use|
      answer = ask(use:)

      assert_response :ok, use
      assert_equal [ [], 2, nil ], answer.values_at("cases", "without_permission", "next"), use
    end
  end

  test "an unknown or missing use is refused with the known ones" do
    keep_case
    [ nil, "", "everything", [ "learn_repairs" ], { learn_repairs: 1 } ].each do |use|
      answer = ask(use:)

      assert_response :bad_request, use.inspect
      assert_equal "use must be one of score_by_code, score_by_car, check_guesses, learn_repairs, answer_owners, train_model, share_outside, keep_long_term", answer["error"]
    end
    assert_equal 0, DataRead.count
  end

  test "a full page names where the next starts, and the pages together hold every case once" do
    PAGE_AND_A_HALF.times { keep_case(last_sent: SENT + (it / 7).seconds) }

    first = ask
    second = ask(**first.fetch("next").symbolize_keys)

    assert_equal [ RepairCasesController::PAGE, nil ], [ first.fetch("cases").size, second["next"] ]
    assert_equal DiagnosisOutcome.order(:uploaded_at, :id).pluck(:outcome_id), case_ids(first) + case_ids(second)
  end

  test "since looks at the last time that any phone sent the case, and the answer is still the judged copy" do
    judged = keep_case
    keep_case(Install.register.first, outcome_id: judged.outcome_id, last_sent: SENT + 5.days, result: "open", fixed: nil, proof: nil, days_to_result: nil)

    [ SENT, SENT + 5.days ].each do |since|
      assert_equal [ [ judged.outcome_id, "confirmed", (SENT + 5.days).iso8601 ] ], ask(since: since.iso8601).fetch("cases").map { it.values_at("case_id", "result", "last_sent_at") }
    end
    assert_empty case_ids(ask(since: (SENT + 5.days + 1.second).iso8601))
  end

  test "a case that is sent again between two pages shows on the later page with its new copy" do
    moved = keep_case
    (RepairCasesController::PAGE - 1).times { keep_case(last_sent: SENT + 1.day) }
    first = ask
    moved.update!(result: "failed", uploaded_at: SENT + 2.days)

    second = ask(**first.fetch("next").symbolize_keys)

    assert_equal [ "confirmed", "failed" ], [ first, second ].map { |page| page.fetch("cases").find { it["case_id"] == moved.outcome_id }["result"] }
    assert_equal 1, second.fetch("cases").size
  end

  test "no key, a wrong key, an install token, or an unset server key is not found" do
    [ nil, "wrong", KEY.chop ].each do |key|
      ask(key:)
      assert_response :not_found, key.inspect
    end
    get "/repair_cases", params: { use: "learn_repairs", since: "2026-12-01T00:00:00Z" }, headers: bearer(register)
    assert_response :not_found
    Rails.configuration.x.feedback_read_key = nil
    ask
    assert_response :not_found
  end

  test "the route it replaces is gone" do
    get "/diagnosis_outcomes", params: { since: "2026-12-01T00:00:00Z" }, headers: { "X-Otto-Admin-Key" => KEY }

    assert_response :not_found
  end
end
