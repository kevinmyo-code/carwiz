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

  test "an install gets a cartesia token and a bedrock key that last an hour" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    body = response.parsed_body
    assert_equal 3600, body["expires_in"]
    assert_equal "cartesia-access-token", body.dig("cartesia", "token")
    assert_equal "us-east-2", body.dig("bedrock", "region")
    assert_match(/\Abedrock-api-key-/, body.dig("bedrock", "key"))
    assert_equal [ 1, 24 ], body.values_at("voice_keys_today", "daily_voice_key_limit")
  end

  test "the cartesia token is asked for with the server's key, both grants, and the same hour" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    asked = @cartesia.requests.pop
    assert_equal "/access-token", asked.target
    assert_equal "Bearer test-cartesia-key", asked.headers["authorization"]
    assert_equal "2026-08-14", asked.headers["cartesia-version"]
    assert_equal({ "grants" => { "tts" => true, "stt" => true }, "expires_in" => 3600 }, JSON.parse(asked.body))
  end

  test "a request without an install token is refused" do
    post "/voice_tokens"

    assert_response :unauthorized
  end

  test "past 24 a day an install is refused and cartesia is not asked" do
    24.times do
      @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
      post "/voice_tokens", headers: bearer(@token)
    end

    post "/voice_tokens", headers: bearer(@token)

    assert_response :too_many_requests
    assert_equal 24, response.parsed_body["voice_keys_today"]
    assert_equal 24, @cartesia.requests.size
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
