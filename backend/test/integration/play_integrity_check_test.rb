require "test_helper"

class PlayIntegrityCheckTest < ActionDispatch::IntegrationTest
  include AppCheckFlow
  include CapturedLog

  setup { @token = register }

  test "a genuine app on a genuine phone passes, keeps its evidence, and is offered no further check" do
    assert_equal({ "outcome" => "passed" }, prove_android(@token))

    assert_response :ok
    check = check_of(@token)
    assert_equal [ "android", "passed", [] ], [ check.platform, check.outcome, check.reasons ]
    assert_equal({
      "app_verdict" => "PLAY_RECOGNIZED", "device_labels" => %w[MEETS_BASIC_INTEGRITY MEETS_DEVICE_INTEGRITY],
      "licensing_verdict" => "LICENSED", "version_code" => "42", "testing_response" => false
    }, check.evidence)
    assert_not_includes ask_keys(@token), "app_check"
  end

  test "google gets a grant signed by the service account's key, then the token to decode" do
    prove_android(@token)

    grant, decode = 2.times.map { @google.requests.pop }
    form = URI.decode_www_form(grant.body).to_h
    assert_equal [ "/token", "urn:ietf:params:oauth:grant-type:jwt-bearer" ], [ grant.target, form["grant_type"] ]
    claims, header = JWT.decode(form["assertion"], SERVICE_KEY.public_key, true, algorithm: "RS256")
    assert_equal SERVICE_KEY_ID, header["kid"]
    assert_equal [ SERVICE_EMAIL, "https://www.googleapis.com/auth/playintegrity", "#{@google.url}/token" ], claims.values_at("iss", "scope", "aud")
    assert_operator claims["exp"] - claims["iat"], :<=, 3600
    assert_equal [ "/v1/com.kevinmyo.otto:decodeIntegrityToken", "Bearer google-access-token" ], [ decode.target, decode.headers["authorization"] ]
    assert_equal({ "integrity_token" => "play-token-sentinel" }, JSON.parse(decode.body))
  end

  test "each thing that is not genuine is its own reason, and several are all kept" do
    {
      { requestDetails: { requestPackageName: "com.example.other" } } => %w[wrong_package],
      { requestDetails: { nonce: Base64.urlsafe_encode64("n" * 32) } } => %w[wrong_nonce],
      { requestDetails: { nonce: "not base64!" } } => %w[wrong_nonce],
      { requestDetails: { nonce: nil } } => %w[wrong_nonce],
      { appIntegrity: { appRecognitionVerdict: "UNRECOGNIZED_VERSION" } } => %w[app_not_recognized],
      { appIntegrity: { packageName: "com.example.other" } } => %w[app_not_recognized],
      { appIntegrity: { appRecognitionVerdict: "UNEVALUATED", packageName: nil } } => %w[app_not_evaluated],
      { deviceIntegrity: { deviceRecognitionVerdict: %w[MEETS_BASIC_INTEGRITY] } } => %w[device_not_trusted],
      { deviceIntegrity: { deviceRecognitionVerdict: nil } } => %w[device_not_trusted],
      { requestDetails: "odd", appIntegrity: [ "odd" ], deviceIntegrity: 7, accountDetails: nil } => %w[wrong_package wrong_nonce app_not_recognized device_not_trusted]
    }.each do |changes, reasons|
      token = Install.register.last

      assert_equal({ "outcome" => "failed" }, prove_android(token, changes:), changes.inspect)
      assert_equal [ "failed", reasons ], judged(token), changes.inspect
    end
  end

  test "the nonce matches in either Base64 alphabet, padded or not" do
    offer = nonce = nil
    until nonce&.match?(/[-_]/)
      offer = AppCheckChallenge.issue(Install.authenticate(@token).id).offer.stringify_keys
      nonce = offer["nonce"]
    end
    bytes = nonce_bytes(offer)

    [ Base64.urlsafe_encode64(bytes), Base64.strict_encode64(bytes), Base64.strict_encode64(bytes).delete("=") ].each do |spelled|
      check_of(@token)&.destroy!

      assert_equal({ "outcome" => "passed" }, prove_android(@token, offer:, changes: { requestDetails: { nonce: spelled } }), spelled)
    end
  end

  test "evidence keeps only short words of the expected kind, and marks a testing response" do
    prove_android(@token, changes: {
      appIntegrity: { appRecognitionVerdict: "x" * 500, versionCode: { a: 1 } },
      deviceIntegrity: { deviceRecognitionVerdict: [ "MEETS_DEVICE_INTEGRITY", "<b>", 7, "A" * 61 ] },
      accountDetails: { appLicensingVerdict: "un\0licensed" },
      testingDetails: { isTestingResponse: true }
    })

    assert_equal({ "device_labels" => %w[MEETS_DEVICE_INTEGRITY], "testing_response" => true }, check_of(@token).evidence)
  end

  test "a token that google cannot read is a failure" do
    google_grants
    @google.reply(400, { error: { status: "INVALID_ARGUMENT", message: "secret detail" } }.to_json)

    assert_equal({ "outcome" => "failed" }, prove(@token, { platform: "android", challenge: offer_to(@token)["challenge"], integrity_token: "junk" }))
    assert_equal [ "failed", %w[token_unreadable] ], judged(@token)
  end

  test "when google refuses, is busy, or does not answer, the check is undecided and says which" do
    api_error = ->(status) { { error: { status:, message: "message-sentinel" } }.to_json }
    grant = [ 200, { access_token: "google-access-token" }.to_json ]
    {
      [ [ 400, { error: "invalid_grant", error_description: "message-sentinel" }.to_json ] ] => %w[google_refused invalid_grant],
      [ [ 401, "{}" ] ] => %w[google_refused unknown],
      [ [ 503, "down" ] ] => %w[google_unreachable unknown],
      [ [ 204, "" ] ] => %w[google_unreachable unknown],
      [ [ 200, "{}" ] ] => %w[google_unreachable],
      [ grant, [ 401, api_error["UNAUTHENTICATED"] ] ] => %w[google_refused UNAUTHENTICATED],
      [ grant, [ 403, api_error["PERMISSION_DENIED"] ] ] => %w[google_refused PERMISSION_DENIED],
      [ grant, [ 429, api_error["RESOURCE_EXHAUSTED"] ] ] => %w[google_busy RESOURCE_EXHAUSTED],
      [ grant, [ 500, api_error["odd word!"] ] ] => %w[google_unreachable unknown],
      [ grant, [ "garbled", "{}" ] ] => %w[google_unreachable Net::HTTPBadResponse],
      [ grant, [ 200, "not gzip", { "content-encoding" => "gzip" } ] ] => %w[google_unreachable Zlib::DataError],
      [ grant, [ 200, "<html>" ] ] => %w[google_unreachable],
      [ grant, [ 200, "[]" ] ] => %w[google_unreachable],
      [ grant, [ 200, { tokenPayloadExternal: "odd" }.to_json ] ] => %w[google_unreachable]
    }.each do |replies, (reason, logged)|
      token = Install.register.last
      challenge = offer_to(token)["challenge"]
      replies.each { @google.reply(*it) }

      log = capture_log { assert_equal({ "outcome" => "undecided" }, prove(token, { platform: "android", challenge:, integrity_token: "t" }), replies.inspect) }

      assert_equal [ "undecided", [ reason ] ], judged(token), replies.inspect
      assert_match(/app_check_google call=\w+ status=\w+ error=#{logged}$/, log) if logged
      assert_not_includes log, "message-sentinel"
    end
  end

  test "a stalled google holds four checks and no more, and lets go of them when it answers" do
    verdicts = Thread::Queue.new
    integrity = PlayIntegrity.configured
    checks = Array.new(5) { Thread.new { verdicts << integrity.judge(AppCheckClaim::IntegrityToken.new(token: "t"), nonce: "n") } }

    assert_equal AppCheckVerdict.undecided("backend_busy"), verdicts.pop(timeout: 2)
    4.times { @google.reply(503, "down") }
    checks.each(&:join)

    assert_equal [ AppCheckVerdict.undecided("google_unreachable") ] * 4, Array.new(4) { verdicts.pop }
    assert_equal({ "outcome" => "passed" }, prove_android(@token))
  end
end
