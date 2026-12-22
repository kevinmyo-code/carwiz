require "test_helper"
require "socket"

class RequestLogPrivacyTest < ServerTestCase
  include IdentityTokens
  include AppleId
  include SyncRequests

  IPV4 = "198.51.100.23".freeze
  IPV6 = "2001:db8::23".freeze

  def get(path, headers)
    send_request(Net::HTTP::Get, path, headers)
  end

  def logged
    rails = capture_log { yield }
    rails + @puma_log.string
  end

  test "a request line keeps the method, path, and request id and drops an IPv4 client address" do
    response = nil
    log = logged { response = get("/install", "X-Forwarded-For" => IPV4) }

    assert_includes log, %(Started GET "/install")
    assert_includes log, "[#{response["x-request-id"]}]"
    refute_includes log, IPV4
  end

  test "a request line drops an IPv6 client address" do
    log = logged { get("/install", "X-Forwarded-For" => IPV6) }

    assert_includes log, %(Started GET "/install")
    refute_includes log, IPV6
  end

  test "conflicting client address headers reach no log line" do
    log = logged { get("/install", "X-Forwarded-For" => IPV4, "Client-IP" => IPV6) }

    assert_includes log, %(Started GET "/install")
    refute_includes log, IPV4
    refute_includes log, IPV6
  end

  test "a rate-limited request with conflicting client address headers is served and no line holds either address" do
    response = nil
    log = logged { response = send_request(Net::HTTP::Post, "/installs", "X-Forwarded-For" => IPV4, "Client-IP" => IPV6) }

    assert_equal "201", response.code
    refute_includes log, IPV4
    refute_includes log, IPV6
  end

  test "Puma's error line for a malformed request drops the client address" do
    port = @backend.connected_ports.first
    socket = TCPSocket.new("127.0.0.1", port)
    socket.write("GET /install HTTP/1.1\r\nHost: x\r\nX-Forwarded-For: #{IPV4}\r\nnot a header\r\n\r\n")
    socket.read

    assert eventually { @puma_log.string.include?("/install") }
    refute_includes @puma_log.string, IPV4
  ensure
    socket&.close
  end

  test "sign-in, its nonce, the identity token, and the profile name reach no log line" do
    key_server = FakeVendor.new
    kept = Rails.configuration.x.sign_in_providers
    Rails.configuration.x.sign_in_providers = fake_providers(key_server.url)
    key_server.reply(200, jwks)
    token = register
    json = { "Authorization" => "Bearer #{token}", "Content-Type" => "application/json" }
    id_token = nonce = signed_in = nil

    log = logged do
      nonce = JSON.parse(send_request(Net::HTTP::Post, "/sign_in/nonce", json).body).fetch("nonce")
      id_token = signed(claims_for("google", nonce:, sub: "subject-sentinel-7f3a"))
      signed_in = send_request(Net::HTTP::Post, "/sign_in", json, { provider: "google", id_token:, nonce: }.to_json)
      send_request(Net::HTTP::Patch, "/profile", json, { name: "Name Sentinel" }.to_json)
    end

    assert_equal "200", signed_in.code
    assert_includes log, "sign_in outcome=signed_in provider=google new_user=true status=200"
    [ token, nonce, id_token, id_token.split(".")[1], "subject-sentinel-7f3a", "Name Sentinel" ].each { refute_includes log, it }
  ensure
    Rails.configuration.x.sign_in_providers = kept
    key_server&.close
  end

  test "apple's code, tokens, client secret, and subject reach no log line at sign-in or at deletion" do
    key_server = FakeVendor.new
    kept = Rails.configuration.x.sign_in_providers
    Rails.configuration.x.sign_in_providers = fake_providers(key_server.url)
    key_server.reply(200, jwks)
    use_fake_apple
    token = register
    json = { "Authorization" => "Bearer #{token}", "Content-Type" => "application/json" }
    statuses = nil

    log = logged do
      nonce = JSON.parse(send_request(Net::HTTP::Post, "/sign_in/nonce", json).body).fetch("nonce")
      apple_grants("subject-sentinel", "refresh-sentinel")
      apple_refuses("invalid_request")
      body = { provider: "apple", id_token: signed(claims_for("apple", nonce:, sub: "subject-sentinel")), authorization_code: CODE }
      statuses = [ send_request(Net::HTTP::Post, "/sign_in?#{URI.encode_www_form(authorization_code: CODE)}", json, body.to_json), send_request(Net::HTTP::Delete, "/account", json) ].map(&:code)
    end

    assert_equal %w[200 204], statuses
    assert_includes log, "apple_id call=revoke status=400 error=invalid_request"
    secrets = asked_of_apple.map { it[:form]["client_secret"] }
    assert_equal 2, secrets.size
    [ CODE, "refresh-sentinel", "apple-access-token", "subject-sentinel", AppleRevocation.sole.sealed_token, *secrets ].each { refute_includes log, it }
  ensure
    Rails.configuration.x.sign_in_providers = kept
    key_server&.close
    restore_apple if @apple
  end

  test "no key, sealed record, record id, or user id of a sync request reaches a log line" do
    token = signed_in("mine")
    user_id = user_of(token).id
    json = { "Authorization" => "Bearer #{token}", "Content-Type" => "application/json" }
    given = nil
    sent = [ record("car", size: 300), deleted("entry") ]

    log = logged do
      given = JSON.parse(send_request(Net::HTTP::Post, "/sync/key", json).body)
      push = { key_id: given["key_id"], after: 0, records: sent }
      statuses = [ push, push, push.merge(records: sent * 2), push.merge(note: "x"), push.merge(records: sent.first), push.merge(entry: sent.first.except(:id)) ].map { send_request(Net::HTTP::Post, "/sync/garage", json, it.to_json).code }
      statuses << send_request(Net::HTTP::Post, "/sync/garage", json, push.to_json.chop).code
      statuses << send_request(Net::HTTP::Post, "/sync/garage", json, push.to_json.sub('"sealed":"', '"sealed":')).code
      statuses << send_request(Net::HTTP::Get, "/sync/garage?after=0&key_id=#{given["key_id"]}", json).code
      statuses << send_request(Net::HTTP::Get, "/sync/garage?after=7&key_id=#{given["key_id"]}", json).code
      assert_equal %w[200 409 400 400 400 400 400 400 200 409], statuses
    end

    assert_includes log, "synced_records store=garage outcome=pushed records=2 deleted=1 status=200"
    assert_includes log, "synced_records store=garage outcome=pulled records=2 more=false status=200"
    secrets = [ token, user_id, given["key_id"], given["key"], SyncKey.sole.wrapped_key, *sent.map { it[:id] }, sent.first[:sealed].first(16), "car".unpack1("H*") + "2e" * 4 ]
    secrets.each { refute_includes log, it }
  end

  test "an app check logs its outcome, platform, and reasons, and none of its proof" do
    token = register
    install_id = Install.authenticate(token).id
    offer = AppCheckChallenge.issue(install_id).offer
    key_id, attestation = [ "key-id-sentinel-#{"k" * 16}", "attestation-sentinel" ].map { Base64.strict_encode64(it) }
    json = { "Authorization" => "Bearer #{token}", "Content-Type" => "application/json" }
    with_app_check do |google|
      google.reply(200, { access_token: "access-token-sentinel" }.to_json)
      google.reply(200, { tokenPayloadExternal: {} }.to_json)

      log = logged do
        [
          { platform: "android", challenge: offer[:challenge], integrity_token: "integrity-token-sentinel" },
          { platform: "ios", challenge: offer[:challenge], key_id:, attestation: },
          { platform: "ios", challenge: "challenge-sentinel", unproven: "gave_up" }
        ].each { |body| send_request(Net::HTTP::Post, "/app_checks", json, body.to_json) }
      end

      assert_includes log, "app_check outcome=failed platform=android reasons=wrong_package,wrong_nonce,app_not_recognized,device_not_trusted status=200"
      assert_includes log, "app_check outcome=failed platform=ios reasons=attestation_unreadable status=200"
      assert_includes log, "app_check outcome=refused why=challenge status=400"
      assert_empty log.lines.grep(/app_check outcome=/).grep(/#{install_id}/)
      [ token, offer[:challenge], offer[:nonce], key_id, attestation, "integrity-token-sentinel", "access-token-sentinel", "challenge-sentinel" ].each { refute_includes log, it }
    end
  end

  def with_app_check
    google = FakeVendor.new
    settings = Rails.configuration.x
    names = %i[play_integrity_account apple_team_id google_oauth_url play_integrity_url]
    kept = names.to_h { [ it, settings.public_send(it) ] }
    settings.play_integrity_account = GoogleServiceAccount.new(client_email: "a@example.com", private_key_id: "k", private_key: KEY)
    settings.apple_team_id = "ABCDE12345"
    settings.google_oauth_url = settings.play_integrity_url = google.url
    yield google
  ensure
    kept&.each { |name, value| settings.public_send("#{name}=", value) }
    google&.close
  end
end
