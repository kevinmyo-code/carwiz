require "test_helper"

class UsageTurnsTest < ActionDispatch::IntegrationTest
  setup { @token = register }

  test "counting a turn raises today's usage" do
    post "/usage/turns", params: { turn_id: "turn-1" }, headers: bearer(@token), as: :json

    assert_response :created
    assert_equal 1, response.parsed_body["turns_today"]
    get "/install", headers: bearer(@token)
    assert_equal 1, response.parsed_body["turns_today"]
  end

  test "the same turn sent twice counts once" do
    2.times { post "/usage/turns", params: { turn_id: "turn-1" }, headers: bearer(@token), as: :json }

    assert_response :ok
    assert_equal 1, response.parsed_body["turns_today"]
  end

  test "past the daily limit a turn is refused and not counted" do
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| post "/usage/turns", params: { turn_id: "turn-#{n}" }, headers: bearer(@token), as: :json }

    post "/usage/turns", params: { turn_id: "one-too-many" }, headers: bearer(@token), as: :json

    assert_response :too_many_requests
    assert_equal limit, response.parsed_body["turns_today"]
  end

  test "a resent turn still answers after the limit is reached" do
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| post "/usage/turns", params: { turn_id: "turn-#{n}" }, headers: bearer(@token), as: :json }

    post "/usage/turns", params: { turn_id: "turn-0" }, headers: bearer(@token), as: :json

    assert_response :ok
  end

  test "a spent repeat under the limit is answered and counted once" do
    UsageTurn::REQUESTS_PER_TURN.times { send_turn("turn-1") }
    assert_equal 1, response.parsed_body["turns_today"]

    send_turn("turn-1")
    assert_response :created
    assert_equal 2, response.parsed_body["turns_today"]

    send_turn("turn-1")
    assert_response :ok
    assert_equal 2, response.parsed_body["turns_today"]
  end

  test "a stale repeat under the limit is answered and counted once" do
    travel_to Time.utc(2026, 12, 12, 12)
    send_turn("turn-1")
    travel 11.minutes

    send_turn("turn-1")
    assert_response :created
    assert_equal 2, response.parsed_body["turns_today"]

    send_turn("turn-1")
    assert_response :ok
    assert_equal 2, response.parsed_body["turns_today"]
  end

  test "each allowed repeat restarts the ten minutes" do
    travel_to Time.utc(2026, 12, 12, 12)
    send_turn("turn-1")
    travel 8.minutes
    send_turn("turn-1")
    travel 8.minutes

    send_turn("turn-1")

    assert_response :ok
    assert_equal 1, response.parsed_body["turns_today"]
  end

  test "a stale repeat of an earlier day's turn is charged to today" do
    travel_to Time.utc(2026, 12, 12, 12)
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| send_turn("turn-#{n}") }
    travel 1.day

    send_turn("turn-0")
    assert_response :created
    assert_equal 1, response.parsed_body["turns_today"]

    (limit - 1).times { |n| send_turn("today-#{n}") }
    send_turn("turn-1")
    assert_response :too_many_requests
    assert_equal limit, response.parsed_body["turns_today"]
  end

  test "repeating one id at the limit answers its own requests and nothing more" do
    limit = Rails.configuration.x.daily_turn_limit

    answered = 100.times.count do
      send_turn("turn-1")
      response.successful?
    end

    assert_equal limit * UsageTurn::REQUESTS_PER_TURN, answered
    assert_equal limit, response.parsed_body["turns_today"]
  end

  test "at the daily limit a repeat answers until its requests run out" do
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| send_turn("turn-#{n}") }

    (UsageTurn::REQUESTS_PER_TURN - 1).times { send_turn("turn-0") }
    assert_response :ok

    send_turn("turn-0")

    assert_response :too_many_requests
    assert_equal limit, response.parsed_body["turns_today"]
  end

  test "at the daily limit a stale repeat is refused" do
    travel_to Time.utc(2026, 12, 12, 12)
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| send_turn("turn-#{n}") }

    travel 11.minutes do
      send_turn("turn-0")

      assert_response :too_many_requests
      assert_equal limit, response.parsed_body["turns_today"]
    end
  end

  test "a repeat just after midnight UTC still answers" do
    travel_to Time.utc(2026, 12, 12, 23, 59, 55)
    send_turn("turn-1")
    travel 10.seconds

    send_turn("turn-1")

    assert_response :ok
  end

  test "the limit resets the next day" do
    limit = Rails.configuration.x.daily_turn_limit
    limit.times { |n| post "/usage/turns", params: { turn_id: "turn-#{n}" }, headers: bearer(@token), as: :json }

    travel 1.day do
      post "/usage/turns", params: { turn_id: "tomorrow" }, headers: bearer(@token), as: :json

      assert_response :created
      assert_equal 1, response.parsed_body["turns_today"]
    end
  end

  test "each install has its own count" do
    other = register
    post "/usage/turns", params: { turn_id: "turn-1" }, headers: bearer(@token), as: :json

    post "/usage/turns", params: { turn_id: "turn-1" }, headers: bearer(other), as: :json

    assert_response :created
    assert_equal 1, response.parsed_body["turns_today"]
  end

  test "a turn without an id is a bad request" do
    post "/usage/turns", params: {}, headers: bearer(@token), as: :json

    assert_response :bad_request
  end

  test "a turn id that is not a usable string is a bad request" do
    [ { "a" => 1 }, [ "a", "b" ], "turn-\u0000" ].each do |turn_id|
      post "/usage/turns", params: { turn_id: }, headers: bearer(@token), as: :json

      assert_response :bad_request
    end
  end

  test "a turn id longer than the limit is a bad request" do
    post "/usage/turns", params: { turn_id: "x" * (TurnId::LIMIT + 1) }, headers: bearer(@token), as: :json

    assert_response :bad_request
  end

  test "counting needs a token" do
    post "/usage/turns", params: { turn_id: "turn-1" }, as: :json

    assert_response :unauthorized
  end

  test "a turn counted as an alert answers with the alert cap's own numbers" do
    Install.authenticate(@token).count_turn("call-1-alert-1", day: Date.current, cap: TurnCap.alert)

    send_turn("call-1-alert-1")

    assert_response :ok
    assert_equal({ "alert_turns_today" => 1, "daily_alert_turn_limit" => TurnCap::ALERT_DAILY_LIMIT }, response.parsed_body)
    assert_equal 0, Install.authenticate(@token).turns_on(Date.current)
  end

  test "an alert turn counts against the alert cap and not the voice limit" do
    post "/usage/turns", params: { turn_id: "alert-1", kind: "alert" }, headers: bearer(@token), as: :json

    assert_response :created
    assert_equal({ "alert_turns_today" => 1, "daily_alert_turn_limit" => TurnCap::ALERT_DAILY_LIMIT }, response.parsed_body)
    get "/install", headers: bearer(@token)
    assert_equal 0, response.parsed_body["turns_today"]
  end

  test "past the alert cap an alert turn is refused and the voice limit is untouched" do
    TurnCap::ALERT_DAILY_LIMIT.times { |n| send_alert("alert-#{n}") }

    send_alert("one-too-many")

    assert_response :too_many_requests
    assert_equal TurnCap::ALERT_DAILY_LIMIT, response.parsed_body["alert_turns_today"]
    send_turn("turn-1")
    assert_response :created
    assert_equal 1, response.parsed_body["turns_today"]
  end

  test "a kind other than alert is a bad request" do
    [ "user", "distil", "voice_key", "Alert", "", { "a" => 1 } ].each do |kind|
      post "/usage/turns", params: { turn_id: "turn-1", kind: }, headers: bearer(@token), as: :json

      assert_response :bad_request
    end
    get "/install", headers: bearer(@token)
    assert_equal 0, response.parsed_body["turns_today"]
  end

  private

  def send_alert(turn_id) = post("/usage/turns", params: { turn_id:, kind: "alert" }, headers: bearer(@token), as: :json)

  def send_turn(turn_id) = post("/usage/turns", params: { turn_id: }, headers: bearer(@token), as: :json)
end
