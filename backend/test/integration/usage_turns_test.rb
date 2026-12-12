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
end
