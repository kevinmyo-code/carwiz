require "test_helper"

class AdminMetricsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def metrics(key: KEY)
    get "/admin/metrics", headers: { "X-Otto-Admin-Key" => key }.compact
    response.parsed_body
  end

  test "the admin key reads users, this month's calls and estimated cost, and the heaviest users" do
    travel_to Time.utc(2026, 12, 19, 15) do
      old = Install.create!(token_digest: "old", created_at: Time.utc(2026, 12, 1))
      fresh = Install.create!(token_digest: "fresh")
      Install.create!(token_digest: "idle", created_at: Time.utc(2026, 12, 2))
      old.voice_talks.create!(call_id: "a", day: Date.new(2026, 12, 19), seconds: 600)
      old.voice_talks.create!(call_id: "b", day: Date.new(2026, 12, 3), seconds: 1200)
      old.consults.create!(why: "user_asked", day: Date.new(2026, 12, 19), answer: "Injector.")
      fresh.usage_turns.create!(turn_id: "t1", day: Date.new(2026, 12, 19))
      fresh.feedbacks.create!(kind: "problem", summary: "Cut out.", user_said: "It cut out.", turn_marks: [], app_version: "1", platform: "android")
      fresh.diagnostic_logs.create!(batch_id: "batch-0001", app_version: "1", platform: "android", dropped: 0, lines: [], lines_withheld: 0,
        first_at: Time.current, last_at: Time.current, uploaded_at: Time.current)

      body = metrics

      assert_response :ok
      assert_equal({ "total" => 3, "test_devices" => 0, "new_today" => 1, "new_7d" => 1, "new_30d" => 3, "active_today" => 2, "active_7d" => 2, "active_30d" => 2, "estimated_cents_30d" => 103, "returning_7d" => 1 }, body["users"])
      assert_equal({ "starts_on" => "2026-12-01", "calls" => 2, "talk_minutes" => 30.0, "consults" => 1, "estimated_cents" => 103, "installs_at_spend_cap" => 0 }, body["month"])
      today = body["days"].last
      assert_equal 30, body["days"].size
      assert_equal({ "day" => "2026-12-19", "new_installs" => 1, "active_installs" => 2, "calls" => 1, "talk_minutes" => 10.0, "consults" => 1, "estimated_cents" => 41 }, today)
      assert_equal [ { "install" => old.id.first(8), "estimated_cents" => 103, "talk_minutes" => 30.0, "consults" => 1 } ], body["top_spenders"]
      assert_equal({ "problem" => 1 }, body.dig("signals", "feedback_7d"))
      assert_equal 1, body.dig("signals", "diagnostic_logs_today")
      assert_equal 300, body.dig("caps", "monthly_spend_cap_cents")
    end
  end

  test "test devices stay out of users, calls, charts and top users, and count in cost and profit" do
    travel_to Time.utc(2026, 12, 19, 15) do
      person = Install.create!(token_digest: "person")
      robot = Install.create!(token_digest: "robot", device: :test_lab)
      Install.create!(token_digest: "guessed", device: :likely_test_lab)
      person.voice_talks.create!(call_id: "a", day: Date.new(2026, 12, 19), seconds: 600)
      robot.voice_talks.create!(call_id: "b", day: Date.new(2026, 12, 19), seconds: 60)
      robot.usage_turns.create!(turn_id: "t1", day: Date.new(2026, 12, 19))

      body = metrics

      assert_equal [ 1, 2, 1, 1 ], body["users"].values_at("total", "test_devices", "new_today", "active_today")
      assert_equal [ 1, 10.0, 31 ], body["month"].values_at("calls", "talk_minutes", "estimated_cents")
      assert_equal [ 1, 1, 1 ], body["days"].last.values_at("new_installs", "active_installs", "calls")
      assert_equal [ person.id.first(8) ], body["top_spenders"].map { it["install"] }
      assert_equal({ "charging" => false, "revenue_cents" => 0, "estimated_cost_cents" => 34, "estimated_profit_cents" => -34 }, body["money"])
    end
  end

  test "the 30 day cost covers the days of the 30 day active installs, early in a month too" do
    travel_to Time.utc(2027, 1, 2, 15) do
      install = Install.create!(token_digest: "december", created_at: Time.utc(2026, 12, 1))
      { 29 => 600, 30 => 6_000 }.each { |ago, seconds| install.voice_talks.create!(call_id: "call-#{ago}", day: Date.current - ago, seconds:) }
      install.consults.create!(why: "user_asked", day: Date.current - 5, answer: "Injector.")

      assert_equal [ 1, 41 ], metrics["users"].values_at("active_30d", "estimated_cents_30d")
    end
  end

  test "a call that talks across midnight UTC is one call for the month and counts on each day it talked" do
    travel_to Time.utc(2026, 12, 19, 15) do
      install = Install.create!(token_digest: "night")
      other = Install.create!(token_digest: "other")
      install.voice_talks.create!(call_id: "late", day: Date.new(2026, 12, 18), seconds: 300)
      install.voice_talks.create!(call_id: "late", day: Date.new(2026, 12, 19), seconds: 120)
      other.voice_talks.create!(call_id: "late", day: Date.new(2026, 12, 19), seconds: 60)

      body = metrics

      assert_equal 2, body.dig("month", "calls")
      assert_equal [ 1, 2 ], body["days"].last(2).map { it["calls"] }
    end
  end

  test "no key or a wrong key is not found" do
    [ nil, "wrong" ].each do |key|
      metrics(key:)
      assert_response :not_found
    end
  end

  test "the dashboard page holds no data and asks for the key" do
    get "/admin"

    assert_response :ok
    assert_includes response.body, "Otto control center"
    assert_includes response.body, "/admin/metrics"
  end
end
