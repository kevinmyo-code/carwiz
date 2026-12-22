require "test_helper"

class FeedbackFilingTest < ActionDispatch::IntegrationTest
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

  def send_feedback(summary = "Show fuel economy in the app.")
    post "/feedback", params: { type: "suggestion", summary:, user_said: "Show my fuel economy.", app_version: "0.4.1", platform: "android" },
      headers: bearer(@token), as: :json
  end

  def github_opens(number) = @github.reply(201, { number:, html_url: "https://github.com/owner/reports/issues/#{number}" }.to_json)

  def github_fails = @github.reply(502, { message: "Server Error" }.to_json)

  def asked = Array.new(@github.requests.size) { @github.requests.pop }

  test "kept feedback opens an issue in the configured repo with the token, and the row keeps its number" do
    github_opens(17)

    send_feedback

    assert_response :created
    request = asked.sole
    assert_equal [ "/repos/owner/reports/issues", "Bearer test-issues-token", "2022-11-28" ],
      [ request.target, request.headers["authorization"], request.headers["x-github-api-version"] ]
    issue = JSON.parse(request.body)
    assert_equal [ "[suggestion] Show fuel economy in the app.", [ "user-report", "untrusted", "suggestion" ] ], issue.values_at("title", "labels")
    assert_includes issue["body"], "Show my fuel economy."
    assert_equal 17, Feedback.sole.github_issue
  end

  test "when GitHub fails the user still gets 201, the feedback is kept, and the failure is logged" do
    github_fails

    log = capture_log { send_feedback }

    assert_response :created
    assert_nil Feedback.sole.github_issue
    assert_match(/feedback_issue failed feedback_id=\d+ why="github answered 502"/, log)
    assert_not_includes log, "test-issues-token"
  end

  test "with no target configured the feedback is kept unfiled and the skip is logged" do
    Rails.configuration.x.feedback_issues = nil

    log = capture_log { send_feedback }

    assert_response :created
    assert_nil Feedback.sole.github_issue
    assert_match(/feedback_issue skipped why=not_configured/, log)
    assert_equal 0, @github.requests.size
  end

  test "the daily run files feedback left unfiled, oldest first, and never files a row twice" do
    github_fails
    send_feedback("First.")
    github_opens(5)
    send_feedback("Second.")
    asked
    github_opens(6)

    DailyExpiry.run_once
    DailyExpiry.run_once

    assert_equal [ "[suggestion] First." ], asked.map { JSON.parse(it.body)["title"] }
    assert_equal [ 6, 5 ], Feedback.order(:id).pluck(:github_issue)
  end

  def leave_unfiled(count)
    Rails.configuration.x.feedback_issues = nil
    count.times { send_feedback }
    Rails.configuration.x.feedback_issues = TARGET
  end

  test "an unfiled pass stops when GitHub is down or turns the token away, and leaves the rest for the next run" do
    leave_unfiled(3)

    [ 401, 403, 429, 502 ].each do |status|
      @github.reply(status, {}.to_json)

      FeedbackFiling.file_unfiled

      assert_equal 1, asked.size, status
      assert_equal 3, Feedback.unfiled.count, status
    end
  end

  test "a report that GitHub refuses does not hold back the ones after it" do
    leave_unfiled(3)
    @github.reply(422, { message: "Validation Failed" }.to_json)
    github_opens(5)
    github_opens(6)

    FeedbackFiling.file_unfiled

    assert_equal [ nil, 5, 6 ], Feedback.order(:id).pluck(:github_issue)
  end

  def opens_after(number, &)
    Object.new.tap { |issues| issues.define_singleton_method(:open) { |_| yield; number } }
  end

  test "an issue that opens after the install was deleted is queued for deletion" do
    leave_unfiled(1)

    FeedbackFiling.file(Feedback.sole, opens_after(17) { delete "/install", headers: bearer(@token) })

    assert_response :no_content
    assert_equal [ 0, [ 17 ] ], [ Feedback.count, FeedbackIssueDeletion.pluck(:github_issue) ]
  end

  test "of two issues opened for one report at the same time, the later one is queued for deletion" do
    leave_unfiled(1)

    FeedbackFiling.file(Feedback.sole, opens_after(18) { Feedback.sole.update!(github_issue: 17) })

    assert_equal [ 17, [ 18 ] ], [ Feedback.sole.github_issue, FeedbackIssueDeletion.pluck(:github_issue) ]
  end

  test "a row already filed is not filed again" do
    github_opens(9)
    send_feedback

    FeedbackFiling.file(Feedback.sole)

    assert_equal 1, asked.size
    assert_equal 9, Feedback.sole.github_issue
  end
end
