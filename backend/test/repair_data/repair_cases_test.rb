require "test_helper"

class RepairCasesTest < ActiveSupport::TestCase
  include RepairCaseRows

  OPEN = { result: "open", fixed: nil, proof: nil, days_to_result: nil }.freeze
  FIRST_WORDING = Time.utc(2026, 12, 20)
  LATER = SENT + 1.day

  def winner_of(*copies)
    outcome_id = SecureRandom.uuid
    copies.map { keep_case(Install.register.first, outcome_id:, **it) }
    RepairCases.allowing("learn_repairs").where(outcome_id:).pluck(:result, :uploaded_at)
  end

  test "of two copies, the judged one wins, then the last sent, whichever phone came first" do
    judged = {}
    failed_later = { result: "failed", last_sent: LATER }
    waiting_later = { **OPEN, last_sent: LATER }

    [ [ judged, waiting_later, [ "confirmed", SENT ] ], [ judged, failed_later, [ "failed", LATER ] ], [ OPEN, waiting_later, [ "open", LATER ] ] ].each do |one, other, winner|
      assert_equal [ winner ], winner_of(one, other)
      assert_equal [ winner ], winner_of(other, one)
    end
  end

  test "of two judged copies sent at the same time, the newest row wins" do
    assert_equal [ [ "failed", SENT ] ], winner_of({}, { result: "failed" })
    assert_equal [ [ "confirmed", SENT ] ], winner_of({ result: "failed" }, {})
  end

  test "of three copies, one is left in every order" do
    copies = [ {}, { result: "failed", last_sent: LATER }, { **OPEN, last_sent: LATER + 1.day } ]

    copies.permutation.each { assert_equal [ [ "failed", LATER ] ], winner_of(*it) }
  end

  test "a copy that does not allow the use never hides one that does" do
    old = { sent: FIRST_WORDING, last_sent: LATER, result: "failed" }

    assert_equal [ [ "confirmed", SENT ] ], winner_of(old, {})
    assert_equal [ [ "confirmed", SENT ] ], winner_of({}, old)
    assert_equal 2, RepairCases.kept.count
    assert_equal %w[failed failed], RepairCases.kept.pluck(:result)
    assert_equal 0, RepairCases.without_permission("learn_repairs")
  end

  test "a case that no copy allows is counted once" do
    2.times { keep_case(Install.register.first, outcome_id: "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35", sent: FIRST_WORDING) }
    keep_case

    assert_equal [ 1, 0, 2 ], %w[learn_repairs score_by_code train_model].map { RepairCases.without_permission(it) }
  end

  test "test devices are in no count" do
    %i[test_lab likely_test_lab].each { keep_case(Install.register(device: it).first) }

    assert_equal [ 0, 0, 0 ], [ RepairCases.kept.count, RepairCases.allowing("score_by_code").count, RepairCases.without_permission("score_by_code") ]
  end
end
