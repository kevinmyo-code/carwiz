require "test_helper"

class AppleSignInTest < ActionDispatch::IntegrationTest
  include SignInFlow
  include AppleId
  include CapturedLog

  setup do
    use_fake_providers
    use_fake_apple
    @token = register
  end

  teardown do
    restore_providers
    restore_apple
  end

  def assert_refused(status, error)
    assert_response status
    assert_equal({ "error" => error }, response.parsed_body)
    assert_equal [ 0, nil ], [ User.count, Install.authenticate(@token).user_id ]
  end

  test "an apple sign-in exchanges the phone's code with a secret signed by our key" do
    serve_keys
    freeze_time

    apple_sign_in(@token)

    assert_response :ok
    asked = asked_of_apple.sole
    secret = asked[:form].delete("client_secret")
    assert_equal [ "/auth/token", "application/x-www-form-urlencoded" ], asked.values_at(:path, :type)
    assert_equal({ "client_id" => APPLE_CLIENT, "code" => CODE, "grant_type" => "authorization_code" }, asked[:form])
    now = Time.current.to_i
    claims, header = claims_of_secret(secret)
    assert_equal({ "iss" => TEAM_ID, "iat" => now, "exp" => now + 300, "aud" => "https://appleid.apple.com", "sub" => APPLE_CLIENT }, claims)
    assert_equal({ "alg" => "ES256", "kid" => KEY_ID }, header.slice("alg", "kid"))
  end

  test "the token that apple hands out is stored only sealed" do
    serve_keys

    apple_sign_in(@token, refresh_token: "refresh-sentinel")

    row = User.connection.select_value("SELECT users::text FROM users")
    assert_not_includes row, "refresh-sentinel"
    assert_not_includes row, Base64.strict_encode64("refresh-sentinel").delete("=")
  end

  test "an apple sign-in without a code is refused and asks apple nothing" do
    serve_keys

    [ {}, { authorization_code: "" }, { authorization_code: nil } ].each do |fields|
      sign_in(@token, provider: "apple", **fields)

      assert_refused :unauthorized, "invalid_token"
    end
    assert_empty asked_of_apple
  end

  test "a code that apple refuses is refused" do
    serve_keys
    apple_refuses("invalid_grant")

    log = capture_log { sign_in(@token, provider: "apple", authorization_code: CODE) }

    assert_refused :unauthorized, "invalid_token"
    assert_includes log, "apple_id call=token status=400 error=invalid_grant"
  end

  test "a code of another apple account is refused" do
    serve_keys
    apple_grants("someone-else", "refresh-1")

    sign_in(@token, provider: "apple", authorization_code: CODE)

    assert_refused :unauthorized, "invalid_token"
  end

  test "apple down, or answering with no token to keep, makes the provider unavailable" do
    serve_keys
    [ [ 503, "<html>down</html>" ], [ 429, "{}" ], [ 200, "<html>" ], [ 200, { id_token: "x.y.z" }.to_json ], [ 200, { refresh_token: "refresh-1" }.to_json ] ].each do |status, body|
      @apple.reply(status, body)

      sign_in(@token, provider: "apple", authorization_code: CODE)

      assert_refused :service_unavailable, "provider_unavailable"
    end
  end

  test "apple that cannot be reached makes the provider unavailable" do
    serve_keys
    Rails.configuration.x.apple_id_url = "http://127.0.0.1:9"

    sign_in(@token, provider: "apple", authorization_code: CODE)

    assert_refused :service_unavailable, "provider_unavailable"
  end

  test "our own key refused by apple is our failure, and the log tells it apart" do
    serve_keys
    apple_refuses("invalid_client")

    log = capture_log { sign_in(@token, provider: "apple", authorization_code: CODE) }

    assert_refused :service_unavailable, "provider_unavailable"
    assert_includes log, "apple_id call=token status=400 error=invalid_client"
  end

  test "apple sign-in without a key to revoke with is not configured and fetches nothing" do
    without_apple_key

    sign_in(@token, provider: "apple", authorization_code: CODE)

    assert_refused :service_unavailable, "provider_not_configured"
    assert_equal [ 0, [] ], [ @key_server.requests.size, asked_of_apple ]
  end

  test "google sign-in needs no apple key and no code, and asks apple nothing" do
    without_apple_key
    serve_keys

    sign_in(@token)

    assert_response :ok
    assert_empty asked_of_apple
  end
end
