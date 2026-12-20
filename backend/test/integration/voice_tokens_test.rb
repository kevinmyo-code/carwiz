require "test_helper"

class VoiceTokensTest < ActionDispatch::IntegrationTest
  VENDOR_URLS = %i[cartesia_url google_oauth_url google_iam_url gemini_rest_url].freeze

  setup do
    @cartesia = FakeVendor.new
    @google = FakeVendor.new
    @gemini = FakeVendor.new
    @kept_urls = VENDOR_URLS.index_with { Rails.configuration.x.public_send(it) }
    Rails.configuration.x.cartesia_url = @cartesia.url
    Rails.configuration.x.google_oauth_url = @google.url
    Rails.configuration.x.google_iam_url = @google.url
    Rails.configuration.x.gemini_rest_url = @gemini.url
    @token = register
  end

  teardown do
    @kept_urls.each { |name, url| Rails.configuration.x.public_send("#{name}=", url) }
    @cartesia.close
    @google.close
    @gemini.close
  end

  test "an install gets a cartesia token, a vertex token, a bedrock key, and a gemini live token that last ten minutes" do
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    body = response.parsed_body
    assert_equal 600, body["expires_in"]
    assert_equal "cartesia-access-token", body.dig("cartesia", "token")
    assert_equal({ "token" => "vertex-access-token", "project" => "otto-test", "region" => "global" }, body["vertex"])
    assert_equal "us-east-2", body.dig("bedrock", "region")
    assert_match(/\Abedrock-api-key-/, body.dig("bedrock", "key"))
    assert_equal({ "token" => "auth_tokens/gemini-live-token" }, body["gemini_live"])
    assert_equal [ 1, 48 ], body.values_at("voice_keys_today", "daily_voice_key_limit")
    assert_equal [ 0, 30 ], body.values_at("talk_seconds_today", "daily_talk_minutes")
  end

  test "the cartesia token is asked for with the server's key, both grants, and the same ten minutes" do
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    asked = @cartesia.requests.pop
    assert_equal "/access-token", asked.target
    assert_equal "Bearer test-cartesia-key", asked.headers["authorization"]
    assert_equal "2026-08-14", asked.headers["cartesia-version"]
    assert_equal({ "grants" => { "tts" => true, "stt" => true }, "expires_in" => 600 }, JSON.parse(asked.body))
  end

  test "the minter signs in to google with its own key and asks for a ten minute cloud platform token for the caller" do
    vendors_mint

    travel_to(Time.utc(2026, 12, 18, 12)) { post "/voice_tokens", headers: bearer(@token) }

    signed_in, minted = @google.requests.pop, @google.requests.pop
    form = URI.decode_www_form(signed_in.body).to_h
    assert_equal [ "/token", "urn:ietf:params:oauth:grant-type:jwt-bearer" ], [ signed_in.target, form["grant_type"] ]
    claims = verified_claims(form["assertion"])
    assert_equal({ "iss" => "otto-token-minter@otto-test.iam.gserviceaccount.com", "scope" => "https://www.googleapis.com/auth/cloud-platform", "aud" => "#{@google.url}/token" },
      claims.slice("iss", "scope", "aud"))
    assert_equal Time.utc(2026, 12, 18, 12).to_i, claims["iat"]
    assert_equal "/v1/projects/-/serviceAccounts/otto-vertex-caller@otto-test.iam.gserviceaccount.com:generateAccessToken", minted.target
    assert_equal "Bearer minter-access-token", minted.headers["authorization"]
    assert_equal({ "scope" => [ "https://www.googleapis.com/auth/cloud-platform" ], "lifetime" => "600s" }, JSON.parse(minted.body))
  end

  test "the gemini live token is asked for with the server's key, locked to the transcribe model, and lasts ten minutes for any number of sockets" do
    vendors_mint

    travel_to(Time.utc(2026, 12, 18, 12)) { post "/voice_tokens", headers: bearer(@token) }

    asked = @gemini.requests.pop
    assert_equal "/v1beta/auth_tokens", asked.target
    assert_equal "test-gemini-key", asked.headers["x-goog-api-key"]
    assert_equal({ "uses" => 0, "expireTime" => "2026-12-18T12:10:00Z", "newSessionExpireTime" => "2026-12-18T12:10:00Z",
      "bidiGenerateContentSetup" => { "model" => "models/gemini-transcribe-live-1" }, "fieldMask" => "model" }, JSON.parse(asked.body))
  end

  test "a deploy without the vertex secrets sends no gemini live token, because the all gemini stack needs both" do
    kept = Rails.configuration.x.vertex_project
    Rails.configuration.x.vertex_project = nil
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    assert_nil response.parsed_body["gemini_live"]
    assert_empty @gemini.requests
  ensure
    Rails.configuration.x.vertex_project = kept
  end

  test "a deploy without the gemini api key still gets the other keys" do
    kept = Rails.configuration.x.gemini_api_key
    Rails.configuration.x.gemini_api_key = nil
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    assert_equal %w[cartesia vertex bedrock], response.parsed_body.slice("cartesia", "vertex", "bedrock", "gemini_live").keys
  ensure
    Rails.configuration.x.gemini_api_key = kept
  end

  test "a refused gemini live token answers bad gateway" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    @google.reply(200, { access_token: "minter-access-token" }.to_json)
    @google.reply(200, { accessToken: "vertex-access-token" }.to_json)
    @gemini.reply(403, { error: { status: "PERMISSION_DENIED" } }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "gemini auth tokens answered 403", response.parsed_body["error"]
  end

  test "the vertex region comes from the deploy" do
    kept = Rails.configuration.x.vertex_region
    Rails.configuration.x.vertex_region = "us-central1"
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    assert_equal "us-central1", response.parsed_body.dig("vertex", "region")
  ensure
    Rails.configuration.x.vertex_region = kept
  end

  test "a deploy without the bedrock secrets still gets the other keys" do
    kept = Rails.configuration.x.bedrock_token_access_key_id
    Rails.configuration.x.bedrock_token_access_key_id = nil
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    assert_equal %w[cartesia vertex gemini_live], response.parsed_body.slice("cartesia", "vertex", "bedrock", "gemini_live").keys
  ensure
    Rails.configuration.x.bedrock_token_access_key_id = kept
  end

  test "a deploy without the vertex secrets still gets the cartesia token and the bedrock key, and google is not asked" do
    kept = Rails.configuration.x.google_token_minter_key
    Rails.configuration.x.google_token_minter_key = nil
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    assert_equal %w[cartesia bedrock], response.parsed_body.slice("cartesia", "vertex", "bedrock").keys
    assert_empty @google.requests
  ensure
    Rails.configuration.x.google_token_minter_key = kept
  end

  test "a deploy with cartesia but neither model's secrets answers service unavailable and names the vertex ones" do
    kept = Rails.configuration.x.vertex_project, Rails.configuration.x.bedrock_token_access_key_id
    Rails.configuration.x.vertex_project = nil
    Rails.configuration.x.bedrock_token_access_key_id = nil

    post "/voice_tokens", headers: bearer(@token)

    assert_response :service_unavailable
    assert_equal "the backend has no direct voice secrets: VERTEX_PROJECT", response.parsed_body["error"]
  ensure
    Rails.configuration.x.vertex_project, Rails.configuration.x.bedrock_token_access_key_id = kept
  end

  test "a refused google sign in answers bad gateway" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    @google.reply(400, { error: "invalid_grant" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "google oauth answered 400", response.parsed_body["error"]
  end

  test "a refused vertex token answers bad gateway" do
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    @google.reply(200, { access_token: "minter-access-token" }.to_json)
    @google.reply(403, { error: { status: "PERMISSION_DENIED" } }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "google iam credentials answered 403", response.parsed_body["error"]
  end

  test "a minter key that is not a service account key answers bad gateway and google is not asked" do
    kept = Rails.configuration.x.google_token_minter_key
    Rails.configuration.x.google_token_minter_key = "not json"
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "GOOGLE_TOKEN_MINTER_KEY is not a service account key", response.parsed_body["error"]
    assert_empty @google.requests
  ensure
    Rails.configuration.x.google_token_minter_key = kept
  end

  test "a request without an install token is refused" do
    post "/voice_tokens"

    assert_response :unauthorized
  end

  test "past 48 a day an install is refused and cartesia is not asked" do
    48.times do
      vendors_mint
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

  test "once this month's estimated spend reaches the cap the install is refused until the next month and cartesia is not asked" do
    travel_to Time.utc(2026, 12, 18, 21, 30) do
      install = Install.authenticate(@token)
      (1..5).each { install.voice_talks.create!(call_id: "call-#{it}", day: Date.new(2026, 12, it), seconds: 20 * 60) }
      install.consults.create!(why: "user_asked", day: Date.new(2026, 12, 2), answer: "Check the injector.")

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    body = response.parsed_body
    assert_equal [ "spend_limit", "2027-01-01T00:00:00Z" ], body.values_at("why", "resets_at")
    assert_equal [ 320, 300 ], body.values_at("spend_cents_this_month", "monthly_spend_cap_cents")
    assert_empty @cartesia.requests
  end

  test "once today's voice keys for all installs reach the cap any install is refused until tomorrow and cartesia is not asked" do
    travel_to Time.utc(2026, 12, 18, 21, 30) do
      other = Install.register.first
      now = Time.current
      UsageTurn.insert_all(Array.new(TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT) do |n|
        { install_id: other.id, turn_id: "voice-key-#{n}", day: Date.new(2026, 12, 18), kind: TurnCap::VOICE_KEY, created_at: now, updated_at: now }
      end)

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    assert_equal [ "all_installs_limit", "2026-12-19T00:00:00Z" ], response.parsed_body.values_at("why", "resets_at")
    assert_empty @cartesia.requests
  end

  test "last month's spend does not count against this month's cap" do
    vendors_mint
    travel_to Time.utc(2027, 1, 2, 9) do
      Install.authenticate(@token).voice_talks.create!(call_id: "old-call", day: Date.new(2026, 12, 31), seconds: 200 * 60)

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :created
    assert_equal [ 0, 300 ], response.parsed_body.values_at("spend_cents_this_month", "monthly_spend_cap_cents")
  end

  test "a minute short of the daily minutes still gets keys" do
    vendors_mint
    post "/voice_talk", params: { call_id: "call-1", seconds: 29 * 60 }, headers: bearer(@token), as: :json

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
  end

  test "the voice key limit refusal also names the reset time" do
    travel_to Time.utc(2026, 12, 18, 9) do
      48.times do
        vendors_mint
        post "/voice_tokens", headers: bearer(@token)
      end

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    assert_equal [ "daily_limit", "2026-12-19T00:00:00Z" ], response.parsed_body.values_at("why", "resets_at")
  end

  test "voice keys do not count against the daily turn limit" do
    vendors_mint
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

  test "a deploy without the cartesia key answers service unavailable and names it" do
    kept = Rails.configuration.x.cartesia_api_key
    Rails.configuration.x.cartesia_api_key = nil

    post "/voice_tokens", headers: bearer(@token)

    assert_response :service_unavailable
    assert_equal "the backend has no direct voice secrets: CARTESIA_API_KEY", response.parsed_body["error"]
  ensure
    Rails.configuration.x.cartesia_api_key = kept
  end

  private

  def vendors_mint
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    @google.reply(200, { access_token: "minter-access-token", expires_in: 3599, token_type: "Bearer" }.to_json)
    @google.reply(200, { accessToken: "vertex-access-token", expireTime: "2026-12-18T12:10:00Z" }.to_json)
    @gemini.reply(200, { name: "auth_tokens/gemini-live-token" }.to_json)
  end

  def verified_claims(jwt)
    signed, signature = jwt.rpartition(".").then { [ it[0], Base64.urlsafe_decode64(it[2]) ] }
    minter = JSON.parse(Rails.configuration.x.google_token_minter_key)
    assert OpenSSL::PKey::RSA.new(minter["private_key"]).public_key.verify(OpenSSL::Digest.new("SHA256"), signature, signed), "the assertion is signed with the minter's key"
    header, claims = signed.split(".").map { JSON.parse(Base64.urlsafe_decode64(it)) }
    assert_equal({ "alg" => "RS256", "typ" => "JWT", "kid" => "test-key-id" }, header)
    claims
  end
end
