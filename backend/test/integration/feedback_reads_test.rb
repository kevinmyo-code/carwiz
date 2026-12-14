require "test_helper"

class FeedbackReadsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    install = Install.register.first
    @old = install.feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_said: "Show my fuel economy.",
      app_version: "0.4.1", platform: "android", created_at: Time.utc(2026, 12, 1, 9))
    @new = install.feedbacks.create!(kind: "problem", summary: "It keeps disconnecting.", user_said: "It keeps disconnecting.",
      turn_marks: [ [ "turn_start state=listening via=vad" ] ], app_version: "0.4.1", platform: "android", created_at: Time.utc(2026, 12, 13, 9))
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def read(since: "2026-11-01T00:00:00Z", key: KEY, after_id: nil)
    get "/feedback", params: { since:, after_id: }.compact, headers: { "X-Otto-Admin-Key" => key }.compact
  end

  test "the admin key reads every feedback since the time given, oldest first" do
    read

    assert_response :ok
    rows = response.parsed_body.fetch("feedback")
    assert_equal [ @old.id, @new.id ], rows.map { it["id"] }
    assert_equal({ "kind" => "problem", "summary" => "It keeps disconnecting.", "user_said" => "It keeps disconnecting.",
      "turn_marks" => [ [ "turn_start state=listening via=vad" ] ], "app_version" => "0.4.1", "platform" => "android" },
      rows.last.slice("kind", "summary", "user_said", "turn_marks", "app_version", "platform"))
  end

  test "since leaves out older feedback" do
    read(since: "2026-12-10T00:00:00Z")

    assert_equal [ @new.id ], response.parsed_body.fetch("feedback").map { it["id"] }
  end

  test "no key, a wrong key, or an install token is not found" do
    [ nil, "wrong", KEY.chop ].each do |key|
      read(key:)
      assert_response :not_found, key.inspect
    end
    get "/feedback", params: { since: "2026-11-01T00:00:00Z" }, headers: bearer(register)
    assert_response :not_found
  end

  test "with no key set on the server the route is not found, even for an empty key" do
    Rails.configuration.x.feedback_read_key = nil

    [ KEY, "" ].each do |key|
      read(key:)
      assert_response :not_found
    end
  end

  test "a since that is missing or not a time is refused" do
    [ "", "yesterday" ].each do |since|
      read(since:)
      assert_response :bad_request, since
    end
  end

  test "a page holds at most 500 rows and names where the next page starts" do
    install = Install.first
    at = Time.utc(2026, 12, 2, 9)
    Feedback.insert_all(Array.new(FeedbackReadsController::PAGE) do
      { install_id: install.id, kind: "suggestion", summary: "Same time.", user_said: "Same time.", app_version: "0.4.1",
        platform: "android", created_at: at, updated_at: at }
    end)

    read
    first = response.parsed_body
    read(since: first.dig("next", "since"), after_id: first.dig("next", "after_id"))
    second = response.parsed_body

    assert_equal FeedbackReadsController::PAGE, first.fetch("feedback").size
    assert_equal [ @old.id ], first.fetch("feedback").first(1).map { it["id"] }
    ids = (first.fetch("feedback") + second.fetch("feedback")).map { it["id"] }
    assert_equal Feedback.order(:created_at, :id).pluck(:id), ids
    assert_nil second.fetch("next")
  end

  test "a last page has no next" do
    read

    assert_nil response.parsed_body.fetch("next")
  end

  test "an after_id that is not a whole number is refused" do
    [ "x", "1.5" ].each do |after_id|
      read(after_id:)
      assert_response :bad_request, after_id
    end
  end
end
