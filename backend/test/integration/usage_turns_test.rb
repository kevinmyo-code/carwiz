require "test_helper"

class UsageTurnsTest < ActionDispatch::IntegrationTest
  LIMIT = TurnCap::ALERT_DAILY_LIMIT

  setup { @token = register }

  test "counting an alert turn raises today's alert count" do
    send_alert("alert-1")

    assert_response :created
    assert_equal({ "alert_turns_today" => 1, "daily_alert_turn_limit" => LIMIT }, response.parsed_body)
  end

  test "the same turn sent twice counts once" do
    2.times { send_alert("alert-1") }

    assert_response :ok
    assert_equal 1, used
  end

  test "past the daily limit a turn is refused and not counted" do
    LIMIT.times { |n| send_alert("alert-#{n}") }

    send_alert("one-too-many")

    assert_response :too_many_requests
    assert_equal LIMIT, used
  end

  test "a resent turn still answers after the limit is reached" do
    LIMIT.times { |n| send_alert("alert-#{n}") }

    send_alert("alert-0")

    assert_response :ok
  end

  test "a spent repeat under the limit is answered and counted once" do
    UsageTurn::REQUESTS_PER_TURN.times { send_alert("alert-1") }
    assert_equal 1, used

    send_alert("alert-1")
    assert_response :created
    assert_equal 2, used

    send_alert("alert-1")
    assert_response :ok
    assert_equal 2, used
  end

  test "a stale repeat under the limit is answered and counted once" do
    travel_to Time.utc(2026, 12, 12, 12)
    send_alert("alert-1")
    travel 11.minutes

    send_alert("alert-1")
    assert_response :created
    assert_equal 2, used

    send_alert("alert-1")
    assert_response :ok
    assert_equal 2, used
  end

  test "each allowed repeat restarts the ten minutes" do
    travel_to Time.utc(2026, 12, 12, 12)
    send_alert("alert-1")
    travel 8.minutes
    send_alert("alert-1")
    travel 8.minutes

    send_alert("alert-1")

    assert_response :ok
    assert_equal 1, used
  end

  test "a stale repeat of an earlier day's turn is charged to today" do
    travel_to Time.utc(2026, 12, 12, 12)
    LIMIT.times { |n| send_alert("alert-#{n}") }
    travel 1.day

    send_alert("alert-0")
    assert_response :created
    assert_equal 1, used

    (LIMIT - 1).times { |n| send_alert("today-#{n}") }
    send_alert("alert-1")
    assert_response :too_many_requests
    assert_equal LIMIT, used
  end

  test "at the daily limit a repeat answers until its requests run out" do
    LIMIT.times { |n| send_alert("alert-#{n}") }

    (UsageTurn::REQUESTS_PER_TURN - 1).times { send_alert("alert-0") }
    assert_response :ok

    send_alert("alert-0")

    assert_response :too_many_requests
    assert_equal LIMIT, used
  end

  test "at the daily limit a stale repeat is refused" do
    travel_to Time.utc(2026, 12, 12, 12)
    LIMIT.times { |n| send_alert("alert-#{n}") }

    travel 11.minutes do
      send_alert("alert-0")

      assert_response :too_many_requests
      assert_equal LIMIT, used
    end
  end

  test "a repeat just after midnight UTC still answers" do
    travel_to Time.utc(2026, 12, 12, 23, 59, 55)
    send_alert("alert-1")
    travel 10.seconds

    send_alert("alert-1")

    assert_response :ok
  end

  test "the limit resets the next day" do
    LIMIT.times { |n| send_alert("alert-#{n}") }

    travel 1.day do
      send_alert("tomorrow")

      assert_response :created
      assert_equal 1, used
    end
  end

  test "each install has its own count" do
    other = register
    send_alert("alert-1")

    post "/usage/turns", params: { turn_id: "alert-1", kind: "alert" }, headers: bearer(other), as: :json

    assert_response :created
    assert_equal 1, used
  end

  test "a turn without an id is a bad request" do
    post "/usage/turns", params: { kind: "alert" }, headers: bearer(@token), as: :json

    assert_response :bad_request
  end

  test "a turn id that is not a usable string is a bad request" do
    [ { "a" => 1 }, [ "a", "b" ], "turn-\u0000" ].each do |turn_id|
      post "/usage/turns", params: { turn_id:, kind: "alert" }, headers: bearer(@token), as: :json

      assert_response :bad_request
    end
  end

  test "a turn id longer than the limit is a bad request" do
    send_alert("x" * (TurnId::LIMIT + 1))

    assert_response :bad_request
  end

  test "counting needs a token" do
    post "/usage/turns", params: { turn_id: "alert-1", kind: "alert" }, as: :json

    assert_response :unauthorized
  end

  test "a missing kind or a kind other than alert is a bad request and counts nothing" do
    [ nil, "user", "distil", "voice_key", "Alert", "", { "a" => 1 } ].each do |kind|
      post "/usage/turns", params: { turn_id: "turn-1", kind: }.compact, headers: bearer(@token), as: :json

      assert_response :bad_request, kind.inspect
    end
    assert_equal 0, UsageTurn.count
  end

  test "an alert turn id already counted as a voice key is a conflict and counts nothing" do
    Install.authenticate(@token).count_turn("voice-key-1", day: Date.current, cap: TurnCap.voice_key)

    send_alert("voice-key-1")

    assert_response :conflict
    assert_equal 0, used
  end

  private

  def send_alert(turn_id) = post("/usage/turns", params: { turn_id:, kind: "alert" }, headers: bearer(@token), as: :json)

  def used = Install.authenticate(@token).turns_on(Date.current, TurnCap::ALERT)
end
