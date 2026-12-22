require "test_helper"

class FeedbackIssueRemovalTest < ActionDispatch::IntegrationTest
  include CapturedLog

  TARGET = FeedbackIssuesTarget::Target.new(token: "test-issues-token", repo: "owner/reports")
  SETTINGS = %i[github_api_url feedback_issues].freeze

  setup do
    @kept = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    @github = FakeVendor.new
    Rails.configuration.x.github_api_url = @github.url
    Rails.configuration.x.feedback_issues = TARGET
    @token = register
  end

  teardown do
    @kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    @github.close
  end

  def filed(number)
    install = Install.authenticate(@token)
    install.feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_said: "Show it.", app_version: "0.4.1",
      platform: "android", github_issue: number)
  end

  def asked = Array.new(@github.requests.size) { @github.requests.pop }

  def github_has(number) = @github.reply(200, { number:, node_id: "I_node#{number}" }.to_json)

  def github_deletes = @github.reply(200, { data: { deleteIssue: { clientMutationId: nil } } }.to_json)

  test "Delete my data queues the install's filed issues, and the daily job deletes each one on GitHub" do
    filed(17)
    filed(nil)

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal [ 17 ], FeedbackIssueDeletion.pluck(:github_issue)
    github_has(17)
    github_deletes

    FeedbackIssueRemoval.remove_queued

    lookup, mutation = asked
    assert_equal "/repos/owner/reports/issues/17", lookup.target
    assert_equal [ "/graphql", { "id" => "I_node17" } ], [ mutation.target, JSON.parse(mutation.body)["variables"] ]
    assert_includes JSON.parse(mutation.body)["query"], "deleteIssue"
    assert_empty FeedbackIssueDeletion.all
  end

  test "an issue that is already gone counts as deleted" do
    FeedbackIssueDeletion.queue([ 21 ])
    @github.reply(410, { message: "This issue was deleted" }.to_json)

    FeedbackIssueRemoval.remove_queued

    assert_equal 1, asked.size
    assert_empty FeedbackIssueDeletion.all
  end

  test "an issue that the token cannot see stays queued, because it may still be there" do
    FeedbackIssueDeletion.queue([ 21 ])
    @github.reply(404, { message: "Not Found" }.to_json)

    FeedbackIssueRemoval.remove_queued

    assert_equal [ 21 ], FeedbackIssueDeletion.pluck(:github_issue)
  end

  test "an issue that GitHub refuses to delete does not hold back the ones after it" do
    FeedbackIssueDeletion.queue([ 21, 22 ])
    github_has(21)
    @github.reply(200, { errors: [ { message: "Must have admin rights" } ] }.to_json)
    github_has(22)
    github_deletes

    FeedbackIssueRemoval.remove_queued

    assert_equal [ 21 ], FeedbackIssueDeletion.pluck(:github_issue)
  end

  test "a run stops when GitHub is down, and leaves the rest for the next run" do
    FeedbackIssueDeletion.queue([ 21, 22 ])
    @github.reply(502, {}.to_json)

    FeedbackIssueRemoval.remove_queued

    assert_equal 1, asked.size
    assert_equal [ 21, 22 ], FeedbackIssueDeletion.order(:github_issue).pluck(:github_issue)
  end

  test "a GitHub failure keeps the deletion queued for the next run and logs it" do
    FeedbackIssueDeletion.queue([ 21 ])
    github_has(21)
    @github.reply(200, { errors: [ { message: "Must have admin rights" } ] }.to_json)

    log = capture_log { FeedbackIssueRemoval.remove_queued }

    assert_equal [ 21 ], FeedbackIssueDeletion.pluck(:github_issue)
    assert_match(/feedback_issue_delete failed issue=21 why="github refused the delete"/, log)
    assert_not_includes log, "test-issues-token"
  end

  test "with no target configured nothing is asked and the deletions stay queued" do
    Rails.configuration.x.feedback_issues = nil
    FeedbackIssueDeletion.queue([ 21 ])

    FeedbackIssueRemoval.remove_queued

    assert_empty asked
    assert_equal [ 21 ], FeedbackIssueDeletion.pluck(:github_issue)
  end
end
