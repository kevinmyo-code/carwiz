require "test_helper"

class FcmSenderTest < ActiveSupport::TestCase
  KEY = OpenSSL::PKey::RSA.new(2048)
  SERVICE_JSON = { project_id: "otto", client_email: "push@otto.iam.gserviceaccount.com", private_key_id: "push-key-1", private_key: KEY.to_pem }.to_json

  setup do
    @now = Time.utc(2026, 12, 21, 18)
    @google, @fcm = FakeVendor.new, FakeVendor.new
    @sender = FcmSender.new(FcmAccount.parse(SERVICE_JSON), oauth_url: @google.url, fcm_url: @fcm.url, clock: -> { @now })
  end

  teardown { [ @google, @fcm ].each(&:close) }

  def google_grants = @google.reply(200, { access_token: "access-#{@google.requests.size + 1}", expires_in: 3599 }.to_json)

  def fcm_answers(status = 200, body = '{"name":"projects/otto/messages/1"}') = @fcm.reply(status, body)

  def gone(status, code) = fcm_answers(status, { error: { status: "NOT_FOUND", details: [ { "@type" => "type.googleapis.com/google.firebase.fcm.v1.FcmError", errorCode: code } ] } }.to_json)

  test "a send signs in as the service account and posts the message for the token" do
    google_grants
    fcm_answers

    assert_equal :sent, @sender.deliver("fcm-1", { notification: { title: "t", body: "b" } })

    assertion = URI.decode_www_form(@google.requests.pop.body).to_h.fetch("assertion")
    claims, = JWT.decode(assertion, KEY.public_key, true, algorithm: "RS256", verify_expiration: false, verify_iat: false)
    assert_equal [ "push@otto.iam.gserviceaccount.com", FcmSender::SCOPE ], claims.values_at("iss", "scope")
    sent = @fcm.requests.pop
    assert_equal "/v1/projects/otto/messages:send", sent.target
    assert_equal "Bearer access-1", sent.headers["authorization"]
    assert_equal({ "notification" => { "title" => "t", "body" => "b" }, "token" => "fcm-1" }, JSON.parse(sent.body)["message"])
  end

  test "the access token is reused until it is due for renewal" do
    2.times { google_grants }
    4.times { fcm_answers }

    3.times { @sender.deliver("fcm-1", {}) }
    @now += FcmSender::TOKEN_REUSED_FOR
    @sender.deliver("fcm-1", {})

    assert_equal 2, @google.requests.size
  end

  test "an unregistered or invalid token reads as gone" do
    google_grants
    gone(404, "UNREGISTERED")
    gone(400, "INVALID_ARGUMENT")

    assert_equal :token_gone, @sender.deliver("fcm-1", {})
    assert_equal :token_gone, @sender.deliver("fcm-1", {})
  end

  test "any other failure raises so the caller retries" do
    google_grants
    fcm_answers(503, '{"error":{"status":"UNAVAILABLE"}}')

    error = assert_raises(FcmSender::Unavailable) { @sender.deliver("fcm-1", {}) }
    assert_includes error.message, "503"
  end

  test "a refused sign-in raises so the caller retries" do
    @google.reply(401, '{"error":"invalid_grant"}')

    assert_raises(FcmSender::Unavailable) { @sender.deliver("fcm-1", {}) }
  end

  test "a bad service account key stops the backend at boot" do
    assert_nil FcmAccount.parse(nil)
    assert_raises(ArgumentError) { FcmAccount.parse(JSON.parse(SERVICE_JSON).except("project_id").to_json) }
    assert_raises(ArgumentError) { FcmAccount.parse('{"project_id":"otto"}') }
    assert_raises(ArgumentError) { FcmAccount.parse("not json") }
  end
end
