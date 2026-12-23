require "test_helper"

class VoiceTokensAnthropicTest < ActionDispatch::IntegrationTest
  include CapturedLog

  KEY = OpenSSL::PKey::EC.generate("prime256v1")
  ORGANIZATION_ID = "6b1f0c1e-52a4-4c0b-9a55-0d6f6c1f3a7e".freeze
  RULE_ID = "fdrl_01Test".freeze
  TOKEN = "anthropic-access-token-sentinel".freeze
  SETTINGS = %i[cartesia_url anthropic_url anthropic_phone_sign_in].freeze

  setup do
    @cartesia = FakeVendor.new
    @anthropic = FakeVendor.new
    @kept = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    Rails.configuration.x.cartesia_url = @cartesia.url
    Rails.configuration.x.anthropic_url = @anthropic.url
    Rails.configuration.x.anthropic_phone_sign_in = AnthropicPhoneSignIn.new(organization_id: ORGANIZATION_ID, federation_rule_id: RULE_ID, private_key: KEY)
    @token = register
  end

  teardown do
    @kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    [ @cartesia, @anthropic ].each(&:close)
  end

  test "a phone gets an anthropic token next to its cartesia token and bedrock key" do
    cartesia_mints
    anthropic_mints

    ask_for_keys

    assert_old_keys
    assert_equal({ "token" => TOKEN }, response.parsed_body["anthropic"])
    assert_equal 1, response.parsed_body["voice_keys_today"]
  end

  test "anthropic is asked once, with the rule, the organization, and an assertion that the registered key verifies" do
    cartesia_mints
    anthropic_mints

    now = Time.utc(2026, 12, 23, 9, 30)
    travel_to(now) { ask_for_keys }

    assert_equal 1, @anthropic.requests.size
    asked = @anthropic.requests.pop
    body = JSON.parse(asked.body)
    assert_equal [ "/v1/oauth/token", "application/json" ], [ asked.target, asked.headers["content-type"] ]
    assert_equal({ "grant_type" => "urn:ietf:params:oauth:grant-type:jwt-bearer", "federation_rule_id" => RULE_ID, "organization_id" => ORGANIZATION_ID }, body.except("assertion"))

    claims, header = travel_to(now) { JWT.decode(body["assertion"], registered_public_key, true, algorithm: "ES256") }
    assert_equal [ "ES256", rfc_7638_thumbprint ], header.values_at("alg", "kid")
    assert_equal({ "iss" => "https://otto.kevinwin.dev", "sub" => "otto-phone", "aud" => "https://api.anthropic.com", "iat" => now.to_i, "exp" => now.to_i + 600 }, claims.except("jti"))
    assert_match(/\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/, claims["jti"])
  end

  test "each request signs its own jti, because anthropic takes each one once" do
    2.times do
      cartesia_mints
      anthropic_mints
      ask_for_keys
    end

    jtis = Array.new(2) { JWT.decode(JSON.parse(@anthropic.requests.pop.body)["assertion"], nil, false).first["jti"] }
    assert_equal 2, jtis.uniq.size
  end

  test "cartesia and anthropic are asked at the same time" do
    replies = Thread.new do
      [ @cartesia, @anthropic ].each { it.requests.pop }
      cartesia_mints
      anthropic_mints
    end

    ask_for_keys

    assert_response :created
    assert_equal TOKEN, response.parsed_body.dig("anthropic", "token")
  ensure
    replies.kill
  end

  test "a server with no sign-in asks nobody at anthropic and answers as before" do
    Rails.configuration.x.anthropic_phone_sign_in = nil
    cartesia_mints

    log = capture_log { ask_for_keys }

    assert_old_keys
    refute response.parsed_body.key?("anthropic")
    refute_includes log, "anthropic"

    get "/voice_tokens", headers: bearer(@token)

    assert_equal({ "bedrock" => { "region" => "us-east-2" } }, response.parsed_body)
    assert_empty @anthropic.requests
  end

  test "an answer from anthropic that holds no usable token leaves the phone its other keys and logs why" do
    error = ->(type) { { type: "error", error: { type:, message: "message-sentinel" } }.to_json }
    [
      [ 401, error["authentication_error"], "anthropic answered 401 authentication_error" ],
      [ 529, error["overloaded_error"], "anthropic answered 529 overloaded_error" ],
      [ 400, error["Word-Sentinel"], "anthropic answered 400" ],
      [ 400, { error: "sentinel" }.to_json, "anthropic answered 400" ],
      [ 503, "<html>sentinel</html>", "anthropic answered 503" ],
      [ 200, "<html>sentinel</html>", "anthropic answered with no token" ],
      [ 200, "[]", "anthropic answered with no token" ],
      [ 200, { expires_in: 600 }.to_json, "anthropic answered with no token" ],
      [ 200, { access_token: "", expires_in: 600 }.to_json, "anthropic answered with no token" ],
      [ 200, { access_token: [ TOKEN ], expires_in: 600 }.to_json, "anthropic answered with no token" ],
      [ 200, { access_token: "#{TOKEN}\n", expires_in: 600 }.to_json, "anthropic answered with no token" ],
      [ 200, { access_token: TOKEN, expires_in: 300 }.to_json, "anthropic answered with a token that ends too soon" ],
      [ 200, { access_token: TOKEN, expires_in: 539 }.to_json, "anthropic answered with a token that ends too soon" ],
      [ 200, { access_token: TOKEN }.to_json, "anthropic answered with a token that ends too soon" ],
      [ "garbled", "{}", "anthropic did not answer: Net::HTTPBadResponse" ]
    ].each do |status, body, why|
      @anthropic.reply(status, body)

      assert_goes_without_anthropic(why)
    end
  end

  test "a token whose bytes are not text leaves the phone its other keys" do
    @anthropic.reply(200, %({"access_token":"token-\xFF","expires_in":600}).b)

    assert_goes_without_anthropic
  end

  test "a token that ends up to a minute early is handed out" do
    cartesia_mints
    anthropic_mints(expires_in: 540)

    ask_for_keys

    assert_equal TOKEN, response.parsed_body.dig("anthropic", "token")
  end

  test "nothing listening at anthropic leaves the phone its other keys and logs why" do
    unused = TCPServer.new("127.0.0.1", 0)
    Rails.configuration.x.anthropic_url = "http://127.0.0.1:#{unused.addr[1]}"
    unused.close

    assert_goes_without_anthropic("anthropic did not answer: Errno::ECONNREFUSED")
  end

  test "a silent anthropic holds the phone for 2 seconds" do
    seconds = seconds_taken { assert_goes_without_anthropic("anthropic did not answer: Net::ReadTimeout") }

    assert_in_delta 2, seconds, 0.9
  end

  test "an anthropic that sends its answer a piece at a time holds the phone for 3 seconds" do
    slow = TCPServer.new("127.0.0.1", 0)
    sending = Thread.new do
      client = slow.accept
      client.write("HTTP/1.1 200 OK\r\n")
      loop { client.write("x-piece: 1\r\n") && sleep(0.2) }
    rescue SystemCallError
      client.close
    end
    Rails.configuration.x.anthropic_url = "http://127.0.0.1:#{slow.addr[1]}"

    seconds = seconds_taken { assert_goes_without_anthropic("anthropic did not answer: execution expired") }

    assert_in_delta 3, seconds, 0.9
  ensure
    sending.kill
    slow.close
  end

  test "a fault in the exchange itself leaves the phone its other keys and prints nothing" do
    Rails.configuration.x.anthropic_phone_sign_in = AnthropicPhoneSignIn.new(organization_id: ORGANIZATION_ID, federation_rule_id: RULE_ID, private_key: "key-sentinel")

    _, printed = capture_io { assert_goes_without_anthropic }

    assert_empty printed
  end

  test "no log line of a request holds the token or the assertion" do
    log = capture_log do
      cartesia_mints
      anthropic_mints
      ask_for_keys
      cartesia_mints
      @anthropic.reply(200, { access_token: TOKEN, expires_in: 300 }.to_json)
      ask_for_keys
    end

    assert_includes log, "voice_keys outcome=minted status=201"
    assertions = Array.new(2) { JSON.parse(@anthropic.requests.pop.body)["assertion"] }
    [ TOKEN, *assertions, *assertions.flat_map { it.split(".") } ].each { refute_includes log, it }
  end

  test "a refused cartesia token answers bad gateway, whatever anthropic says" do
    [ [ 200, { access_token: TOKEN, expires_in: 600 } ], [ 401, {} ] ].each do |status, body|
      @cartesia.reply(401, { error: "bad key" }.to_json)
      @anthropic.reply(status, body.to_json)

      ask_for_keys

      assert_response :bad_gateway
      assert_equal({ "error" => "cartesia answered 401", "why" => "vendor" }, response.parsed_body)
    end
  end

  test "a phone that opens its home screen learns that anthropic is ready, and nobody is asked" do
    get "/voice_tokens", headers: bearer(@token)

    assert_response :ok
    assert_equal({ "bedrock" => { "region" => "us-east-2" }, "anthropic" => { "ready" => true } }, response.parsed_body)
    assert_empty @anthropic.requests
    assert_empty @cartesia.requests
  end

  private

  def cartesia_mints = @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

  def anthropic_mints(expires_in: 600)
    @anthropic.reply(200, { access_token: TOKEN, token_type: "Bearer", expires_in:, scope: "workspace:inference" }.to_json)
  end

  def ask_for_keys = post("/voice_tokens", headers: bearer(@token))

  def assert_old_keys
    assert_response :created
    body = response.parsed_body
    assert_equal [ 600, "cartesia-access-token", "us-east-2" ], [ body["expires_in"], body.dig("cartesia", "token"), body.dig("bedrock", "region") ]
    assert_match(/\Abedrock-api-key-/, body.dig("bedrock", "key"))
  end

  def assert_goes_without_anthropic(why = nil)
    cartesia_mints

    log = capture_log { ask_for_keys }

    assert_old_keys
    refute response.parsed_body.key?("anthropic"), why
    warnings = log.lines.grep(/anthropic/)
    assert_equal 1, warnings.size, log
    assert_includes warnings.sole, "[#{response.headers["x-request-id"]}] anthropic_token outcome=refused why="
    assert_includes warnings.sole, %(why="#{why}"\n) if why
    refute_match(/sentinel/i, log)
  end

  def seconds_taken
    started = Process.clock_gettime(Process::CLOCK_MONOTONIC)
    yield
    Process.clock_gettime(Process::CLOCK_MONOTONIC) - started
  end

  def registered_public_key = OpenSSL::PKey::EC.new(KEY.public_to_pem)

  def rfc_7638_thumbprint
    x, y = KEY.public_key.to_octet_string(:uncompressed).unpack("xa32a32").map { Base64.urlsafe_encode64(it, padding: false) }
    Base64.urlsafe_encode64(OpenSSL::Digest::SHA256.digest(%({"crv":"P-256","kty":"EC","x":"#{x}","y":"#{y}"})), padding: false)
  end
end
