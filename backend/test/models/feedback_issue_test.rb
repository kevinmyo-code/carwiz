require "test_helper"

class FeedbackIssueTest < ActiveSupport::TestCase
  INSTALL_ID = "0f7a5c1e-2b44-4c1a-9a3e-6d2f8b9c0e11".freeze
  MARKS = [ [ "turn_start state=listening via=vad", "end_of_turn reason=model" ], [ "stt_final ms=180 chars=40" ] ].freeze

  def feedback(**fields)
    Feedback.new(id: 42, install_id: INSTALL_ID, kind: "problem", summary: "The app keeps disconnecting from the adapter.",
      user_said: "It keeps dropping the adapter on the highway.", turn_marks: MARKS, app_version: "0.4.1", platform: "android",
      created_at: Time.utc(2026, 12, 14, 9, 30), **fields)
  end

  def issue(**fields) = FeedbackIssue.for(feedback(**fields))

  test "the title names the kind and the summary, and the labels mark a user report of that kind" do
    problem = issue
    suggestion = issue(kind: "suggestion", summary: "Show fuel economy.", turn_marks: nil)

    assert_equal [ "[problem] The app keeps disconnecting from the adapter.", [ "user-report", "untrusted", "problem" ] ], [ problem.title, problem.labels ]
    assert_equal [ "[suggestion] Show fuel economy.", [ "user-report", "untrusted", "suggestion" ] ], [ suggestion.title, suggestion.labels ]
  end

  test "a mention, a link, or HTML in the summary is inert in the title, and the body opens with the untrusted warning" do
    report = issue(summary: "@kevinmyo-code see #12 <img src=x> [x](http://evil)")

    refute_match(/@[a-z]/, report.title)
    refute_match(/#\d/, report.title)
    assert_not_includes report.title, "<img"
    assert report.body.start_with?(FeedbackIssue::WARNING)
  end

  test "a long summary is cut to 80 characters on one line in the title" do
    title = issue(summary: "line one\nline two #{"a" * 200}").title

    assert_equal "[problem] line one line two #{"a" * 59}...", title
  end

  test "the body holds the summary, the user's words, the platform, the version, the time, the feedback id, and a short install reference" do
    body = issue.body

    [
      "The app keeps disconnecting from the adapter.", "It keeps dropping the adapter on the highway.", "platform: android",
      "app_version: 0.4.1", "sent_at: 2026-12-14T09:30:00Z", "feedback_id: 42",
      "install: #{Digest::SHA256.hexdigest(INSTALL_ID).first(12)}"
    ].each { assert_includes body, it }
    assert_not_includes body, INSTALL_ID
  end

  test "a problem's turn marks sit in a collapsed block, and a suggestion has none" do
    assert_match(%r{<details><summary>Turn marks \(2 turns\)</summary>.*turn 1\nturn_start state=listening via=vad\nend_of_turn reason=model\n\nturn 2\nstt_final ms=180 chars=40.*</details>}m, issue.body)
    assert_not_includes issue(kind: "suggestion", turn_marks: nil).body, "<details>"
    assert_not_includes issue(turn_marks: []).body, "<details>"
  end

  test "the user's words sit in a code block that their own backticks cannot close, so a mention notifies nobody" do
    said = "ping @someone\n````\n# heading"
    body = issue(user_said: said).body

    assert_includes body, "`````text\n#{said}\n`````"
  end

  test "the largest turn marks the form allows are cut to keep the body under GitHub's 65,536 characters" do
    body = issue(summary: "`" * 1_000, user_said: "`" * 2_000, turn_marks: [ [ "m" * 300 ] * 100 ] * 5).body

    assert_operator body.length, :<, 65_536
    assert_includes body, FeedbackIssue::MARKS_CUT
  end
end
