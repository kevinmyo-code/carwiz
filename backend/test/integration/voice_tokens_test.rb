require "test_helper"

class VoiceTokensTest < ActionDispatch::IntegrationTest
  setup do
    @cartesia = FakeCartesia.new
    @kept_url = Rails.configuration.x.cartesia_url
    Rails.configuration.x.cartesia_url = @cartesia.url
    @token = register
  end

  teardown do
    Rails.configuration.x.cartesia_url = @kept_url
    @cartesia.close
  end

  test "an install gets a cartesia token and a bedrock key that last ten minutes" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    body = response.parsed_body
    assert_equal 600, body["expires_in"]
    assert_equal "cartesia-access-token", body.dig("cartesia", "token")
    assert_equal "us-east-2", body.dig("bedrock", "region")
    assert_match(/\Abedrock-api-key-/, body.dig("bedrock", "key"))
    assert_equal [ 1, 48 ], body.values_at("voice_keys_today", "daily_voice_key_limit")
    assert_equal [ 0, 30 ], body.values_at("talk_seconds_today", "daily_talk_minutes")
  end

  test "the cartesia token is asked for with the server's key, both grants, and the same ten minutes" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    asked = @cartesia.requests.pop
    assert_equal "/access-token", asked.target
    assert_equal "Bearer test-cartesia-key", asked.headers["authorization"]
    assert_equal "2026-08-14", asked.headers["cartesia-version"]
    assert_equal({ "grants" => { "tts" => true, "stt" => true }, "expires_in" => 600 }, JSON.parse(asked.body))
  end

  test "a request without an install token is refused" do
    post "/voice_tokens"

    assert_response :unauthorized
  end

  test "past 48 a day an install is refused and cartesia is not asked" do
    48.times do
      @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
      post "/voice_tokens", headers: bearer(@token)
    end

    post "/voice_tokens", headers: bearer(@token)

    assert_response :too_many_requests
    assert_equal 48, response.parsed_body["voice_keys_today"]
    assert_equal 48, @cartesia.requests.size
  end

  test "once today's talk reaches the daily minutes the install is refused with the reset time and cartesia is not asked" do
    travel_to Time.utc(2026, 12, 18, 21, 30) do
      post "/voice_talk", params: { call_id: "call-1", seconds: 25 * 60 }, headers: bearer(@token), as: :json
      post "/voice_talk", params: { call_id: "call-2", seconds: 5 * 60 }, headers: bearer(@token), as: :json

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    body = response.parsed_body
    assert_equal "talk_limit", body["why"]
    assert_equal "2026-12-19T00:00:00Z", body["resets_at"]
    assert_equal [ 1800, 30 ], body.values_at("talk_seconds_today", "daily_talk_minutes")
    assert_empty @cartesia.requests
  end

  test "a minute short of the daily minutes still gets keys" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    post "/voice_talk", params: { call_id: "call-1", seconds: 29 * 60 }, headers: bearer(@token), as: :json

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
  end

  test "the voice key limit refusal also names the reset time" do
    travel_to Time.utc(2026, 12, 18, 9) do
      48.times do
        @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
        post "/voice_tokens", headers: bearer(@token)
      end

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    assert_equal [ "daily_limit", "2026-12-19T00:00:00Z" ], response.parsed_body.values_at("why", "resets_at")
  end

  test "voice keys do not count against the daily turn limit" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    post "/voice_tokens", headers: bearer(@token)

    get "/install", headers: bearer(@token)

    assert_equal 0, response.parsed_body["turns_today"]
  end

  test "a refused cartesia token answers bad gateway" do
    @cartesia.reply(401, { error: "bad key" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "cartesia answered 401", response.parsed_body["error"]
  end

  test "a deploy without the voice secrets answers service unavailable and names them" do
    kept = Rails.configuration.x.cartesia_api_key
    Rails.configuration.x.cartesia_api_key = nil

    post "/voice_tokens", headers: bearer(@token)

    assert_response :service_unavailable
    assert_equal "the backend has no direct voice secrets: CARTESIA_API_KEY", response.parsed_body["error"]
  ensure
    Rails.configuration.x.cartesia_api_key = kept
  end
end
