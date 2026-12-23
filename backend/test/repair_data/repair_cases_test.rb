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

  test "a new phone that sends an old case does not widen what the case allows" do
    old_phone = { sent: FIRST_WORDING, last_sent: FIRST_WORDING, **OPEN }
    new_phone = { sent: SENT }

    [ [ old_phone, new_phone ], [ new_phone, old_phone ] ].each { assert_empty winner_of(*it) }
    assert_equal %w[confirmed confirmed], RepairCases.allowing("score_by_code").pluck(:result)
    assert_equal [ [ "score_by_code" ] ] * 2, RepairCases.kept.map { RepairCase.new(it).to_h.dig(:permission, :allows) }
  end

  test "the first and the last send of a case count over all its copies, whichever copy is chosen" do
    chosen = keep_case(sent: SENT + 2.hours, last_sent: SENT + 3.hours)
    keep_case(Install.register.first, outcome_id: chosen.outcome_id, sent: SENT, last_sent: LATER, **OPEN)

    assert_equal [ [ chosen.id, SENT, LATER ] ], RepairCases.kept.map { [ it.id, it.first_sent_at, it.last_sent_at ] }
  end

  test "a case with two copies is counted once, with and without permission" do
    2.times { keep_case(Install.register.first, outcome_id: "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35", sent: FIRST_WORDING) }
    keep_case

    assert_equal [ 1, 0, 2 ], %w[learn_repairs score_by_code train_model].map { RepairCases.without_permission(it) }
  end

  test "robots are in no count" do
    marked = Install.register.first
    marked.create_app_check!(platform: "android", outcome: :undecided, reasons: %w[phone_api_not_available], evidence: {}, checked_at: Time.current)
    [ marked, *%i[test_lab likely_test_lab].map { Install.register(device: it).first } ].each { keep_case(it) }

    assert_equal [ 0, 0, 0 ], [ RepairCases.kept.count, RepairCases.allowing("score_by_code").count, RepairCases.without_permission("score_by_code") ]
  end
end
