require "test_helper"

class VoiceTokensTest < ActionDispatch::IntegrationTest
  setup do
    @cartesia = FakeVendor.new
    @kept_url = Rails.configuration.x.cartesia_url
    Rails.configuration.x.cartesia_url = @cartesia.url
    @token = register
  end

  teardown do
    Rails.configuration.x.cartesia_url = @kept_url
    @cartesia.close
  end

  test "an install gets a cartesia token and a bedrock key that last ten minutes, and nothing else" do
    vendors_mint

    post "/voice_tokens", headers: bearer(@token)

    assert_response :created
    body = response.parsed_body
    assert_equal 600, body["expires_in"]
    assert_equal "cartesia-access-token", body.dig("cartesia", "token")
    assert_equal "us-east-2", body.dig("bedrock", "region")
    assert_match(/\Abedrock-api-key-/, body.dig("bedrock", "key"))
    assert_equal [ nil, nil ], body.values_at("vertex", "gemini_live")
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

  test "a phone that opens its home screen learns the bedrock region and takes no key" do
    get "/voice_tokens", headers: bearer(@token)

    assert_response :ok
    assert_equal({ "bedrock" => { "region" => "us-east-2" } }, response.parsed_body)
    assert_equal 0, UsageTurn.count + VoiceKeyDay.count
    assert_empty @cartesia.requests
  end

  test "a Google Play test device gets no voice keys and cartesia is not asked" do
    post "/installs", params: { device: "test_lab" }, as: :json
    robot = response.parsed_body["token"]

    post "/voice_tokens", headers: bearer(robot)

    assert_response :forbidden
    assert_equal "test_device", response.parsed_body["why"]
    assert_empty @cartesia.requests
  end

  test "a request without an install token is refused" do
    %i[get post].each do |verb|
      public_send(verb, "/voice_tokens")

      assert_response :unauthorized
    end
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
    other = Install.register.last
    travel_to Time.utc(2026, 12, 18, 21, 30) do
      with_all_installs_limit(1) do
        vendors_mint
        post "/voice_tokens", headers: bearer(other)
        assert_response :created

        post "/voice_tokens", headers: bearer(@token)
      end
    end

    assert_response :too_many_requests
    assert_equal [ "all_installs_limit", "2026-12-19T00:00:00Z" ], response.parsed_body.values_at("why", "resets_at")
    assert_equal 1, @cartesia.requests.size
  end

  test "people who only open the app leave the day's voice keys to callers" do
    with_all_installs_limit(1) do
      3.times do
        get "/voice_tokens", headers: bearer(Install.register.last)
        assert_response :ok
      end
      vendors_mint

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :created
  end

  test "deleting an install does not give its keys back to the all installs cap" do
    deleted = Install.register.last
    with_all_installs_limit(2) do
      vendors_mint
      post "/voice_tokens", headers: bearer(deleted)
      delete "/install", headers: bearer(deleted)
      vendors_mint
      post "/voice_tokens", headers: bearer(@token)
      assert_response :created
      vendors_mint

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :too_many_requests
    assert_equal "all_installs_limit", response.parsed_body["why"]
    assert_equal 2, @cartesia.requests.size
  end

  test "a key that cartesia fails to mint counts against neither the install nor all installs" do
    with_all_installs_limit(1) do
      @cartesia.reply(502, { error: "upstream" }.to_json)
      post "/voice_tokens", headers: bearer(@token)
      assert_response :bad_gateway
      vendors_mint

      post "/voice_tokens", headers: bearer(@token)
    end

    assert_response :created
    assert_equal 1, response.parsed_body["voice_keys_today"]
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

  test "a cartesia answer that is not HTTP answers bad gateway and counts no key" do
    @cartesia.reply("garbled", "{}")

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "cartesia did not answer: Net::HTTPBadResponse", response.parsed_body["error"]
    assert_equal 0, Install.authenticate(@token).turns_on(Date.current, TurnCap::VOICE_KEY)
  end

  test "past 120 requests in a clock hour from one address, voice keys are refused until the next hour and cartesia is not asked" do
    ask = ->(token) { post "/voice_tokens", headers: bearer(token), env: { "REMOTE_ADDR" => "198.51.100.23" } }
    travel_to Time.utc(2026, 12, 22, 14, 50)
    120.times do |n|
      vendors_mint if n < TurnCap::VOICE_KEY_DAILY_LIMIT
      ask[@token]
    end
    vendors_mint

    ask[Install.register.last]

    assert_response :too_many_requests
    assert_equal [ "address_limit", "2026-12-22T15:00:00Z" ], response.parsed_body.values_at("why", "resets_at")
    assert_equal TurnCap::VOICE_KEY_DAILY_LIMIT, @cartesia.requests.size

    travel_to Time.utc(2026, 12, 22, 15)
    ask[Install.register.last]
    assert_response :created
  end

  test "a refused cartesia token answers bad gateway" do
    @cartesia.reply(401, { error: "bad key" }.to_json)

    post "/voice_tokens", headers: bearer(@token)

    assert_response :bad_gateway
    assert_equal "cartesia answered 401", response.parsed_body["error"]
  end

  test "a deploy without the bedrock secrets answers service unavailable, names them, and cartesia is not asked" do
    kept = Rails.configuration.x.bedrock_token_access_key_id, Rails.configuration.x.bedrock_token_secret_access_key
    Rails.configuration.x.bedrock_token_access_key_id = nil
    Rails.configuration.x.bedrock_token_secret_access_key = nil

    post "/voice_tokens", headers: bearer(@token)

    assert_response :service_unavailable
    assert_equal "the backend has no direct voice secrets: BEDROCK_TOKEN_ACCESS_KEY_ID, BEDROCK_TOKEN_SECRET_ACCESS_KEY", response.parsed_body["error"]
    assert_empty @cartesia.requests
  ensure
    Rails.configuration.x.bedrock_token_access_key_id, Rails.configuration.x.bedrock_token_secret_access_key = kept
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
  end

  def with_all_installs_limit(limit)
    kept = VoiceKeyDay::LIMIT
    VoiceKeyDay.send(:remove_const, :LIMIT)
    VoiceKeyDay.const_set(:LIMIT, limit)
    yield
  ensure
    VoiceKeyDay.send(:remove_const, :LIMIT)
    VoiceKeyDay.const_set(:LIMIT, kept)
  end
end
