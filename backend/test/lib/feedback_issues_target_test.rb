require "test_helper"

class FeedbackIssuesTargetTest < ActiveSupport::TestCase
  test "no token and no repo means feedback is not filed" do
    assert_nil FeedbackIssuesTarget.parse(nil, "")
  end

  test "a token and an owner/name repo make the target" do
    assert_equal FeedbackIssuesTarget::Target.new(token: "t", repo: "kevin-myo/otto.reports"), FeedbackIssuesTarget.parse("t", "kevin-myo/otto.reports")
  end

  test "a token without a repo, a repo without a token, or a repo that is not owner/name refuses to boot" do
    [ [ "t", nil ], [ nil, "owner/name" ], [ "t", "owner" ], [ "t", "owner/name/issues" ], [ "t", "../name" ] ].each do |token, repo|
      assert_raises(ArgumentError, [ token, repo ].inspect) { FeedbackIssuesTarget.parse(token, repo) }
    end
  end
end
