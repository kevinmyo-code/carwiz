require "test_helper"

class SharingTermsTest < ActiveSupport::TestCase
  include RepairCaseRows

  POLICY = Rails.root.join("../docs/privacy-policy.md")
  FIRST, SECOND, THIRD, FOURTH = SharingTerms::WORDINGS.map(&:from)
  JUST = Rational(1, 1_000_000)
  AROUND_EACH_START = [ FIRST, SECOND, THIRD, FOURTH ].flat_map { [ it - JUST, it, it + JUST ] }.freeze
  CODE = "score_by_code"
  CAR_TOO = [ CODE, "score_by_car" ].freeze
  REPAIRS_TOO = [ *CAR_TOO, "learn_repairs" ].freeze
  CALLS_AND_OWNERS_TOO = [ *CAR_TOO, "check_guesses", "learn_repairs", "answer_owners" ].freeze

  test "the newest wording is the one in the privacy policy" do
    assert_includes POLICY.read, SharingTerms::WORDINGS.last.text, <<~SAY
      docs/privacy-policy.md no longer says what the newest wording in SharingTerms says.
      Add the new text to SharingTerms::WORDINGS with the uses that it allows. Give it a `from` that is after the merge, such as the end of that day,
      because a case that a phone sends before people could read the new wording must not count under it.
    SAY
  end

  test "the wordings are numbered in the order they came, and allow only known uses" do
    assert_equal (1..SharingTerms::WORDINGS.size).to_a, SharingTerms::WORDINGS.map(&:number)
    assert_equal SharingTerms::WORDINGS.map(&:from).sort.uniq, SharingTerms::WORDINGS.map(&:from)
    assert_empty SharingTerms::WORDINGS.flat_map(&:uses) - SharingTerms::USES.keys
  end

  test "a wording holds from its time up to the next one's, and the last has no end" do
    assert_equal [ nil, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4 ], AROUND_EACH_START.map { SharingTerms.at(it)&.number }
    assert_equal 4, SharingTerms.at(Time.utc(2100)).number
  end

  test "a use needs the wording at the first send and the wording at the last send" do
    {
      [ FIRST - JUST, THIRD ] => [],
      [ FIRST, FIRST ] => [ CODE ],
      [ FIRST, THIRD ] => [ CODE ],
      [ SECOND, THIRD ] => CAR_TOO,
      [ THIRD, THIRD ] => REPAIRS_TOO,
      [ THIRD, FOURTH ] => REPAIRS_TOO,
      [ FOURTH, FOURTH ] => CALLS_AND_OWNERS_TOO,
      [ THIRD, FIRST ] => [ CODE ]
    }.each { |(first_sent, last_sent), uses| assert_equal uses, SharingTerms.allowed(first_sent, last_sent), [ first_sent, last_sent ].inspect }
  end

  test "the database picks the same cases as the rule, on and around each boundary of both times" do
    kept = AROUND_EACH_START.product(AROUND_EACH_START).map { |sent, last_sent| keep_case(sent:, last_sent:) }

    SharingTerms::USES.each_key do |use|
      by_rule = kept.select { SharingTerms.allowed(it.created_at, it.uploaded_at).include?(use) }

      assert_equal by_rule.map(&:id), RepairCases.allowing(use).order(:id).ids, use
      assert_equal kept.size - by_rule.size, RepairCases.without_permission(use), use
    end
    assert_equal [ 121, 64, 4, 25, 4, 0, 0, 0 ], SharingTerms::USES.keys.map { RepairCases.allowing(it).count }
  end

  test "a use that is not in the list is refused" do
    [ nil, "", "sell", :score_by_code, [ CODE ] ].each do |use|
      error = assert_raises(SharingTerms::UnknownUse, use.inspect) { SharingTerms.periods(use) }
      assert_includes error.message, "score_by_code, score_by_car, check_guesses, learn_repairs, answer_owners, train_model, share_outside, keep_long_term"
    end
  end
end
