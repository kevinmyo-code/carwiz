require "test_helper"

class FcmSenderTest < ActiveSupport::TestCase
  class FakeTransport
    attr_reader :posts
    attr_accessor :send_answer

    def initialize
      @posts = []
      @send_answer = [ 200, '{"name":"projects/otto/messages/1"}' ]
    end

    def post(url, headers, body)
      posts << [ url, headers, body ]
      url == FcmSender::TOKEN_URL ? [ 200, { access_token: "access-#{posts.size}", expires_in: 3600 }.to_json ] : send_answer
    end

    def sends = posts.reject { it.first == FcmSender::TOKEN_URL }
    def token_asks = posts.select { it.first == FcmSender::TOKEN_URL }
  end

  KEY = OpenSSL::PKey::RSA.new(2048)

  setup do
    @now = Time.utc(2026, 12, 21, 18)
    @transport = FakeTransport.new
    account = FcmAccount.parse({ project_id: "otto", client_email: "push@otto.iam.gserviceaccount.com", private_key: KEY.to_pem }.to_json)
    @sender = FcmSender.new(account, @transport, clock: -> { @now })
  end

  def gone(status, code) = [ status, { error: { status: "NOT_FOUND", details: [ { "@type" => "type.googleapis.com/google.firebase.fcm.v1.FcmError", errorCode: code } ] } }.to_json ]

  test "a send signs in as the service account and posts the message for the token" do
    assert_equal :sent, @sender.deliver("fcm-1", { notification: { title: "t", body: "b" } })

    assertion = URI.decode_www_form(@transport.token_asks.sole.last).to_h.fetch("assertion")
    claims, = JWT.decode(assertion, KEY.public_key, true, algorithm: "RS256", aud: FcmSender::TOKEN_URL, verify_aud: true, verify_expiration: false, verify_iat: false)
    assert_equal [ "push@otto.iam.gserviceaccount.com", FcmSender::SCOPE, @now.to_i, (@now + 1.hour).to_i ], claims.values_at("iss", "scope", "iat", "exp")
    url, headers, body = @transport.sends.sole
    assert_equal "https://fcm.googleapis.com/v1/projects/otto/messages:send", url
    assert_equal "Bearer access-1", headers["authorization"]
    assert_equal({ "notification" => { "title" => "t", "body" => "b" }, "token" => "fcm-1" }, JSON.parse(body)["message"])
  end

  test "the access token is reused until shortly before it expires" do
    3.times { @sender.deliver("fcm-1", {}) }
    @now += 56.minutes
    @sender.deliver("fcm-1", {})

    assert_equal 2, @transport.token_asks.size
  end

  test "an unregistered or invalid token reads as gone" do
    @transport.send_answer = gone(404, "UNREGISTERED")
    assert_equal :token_gone, @sender.deliver("fcm-1", {})

    @transport.send_answer = gone(400, "INVALID_ARGUMENT")
    assert_equal :token_gone, @sender.deliver("fcm-1", {})
  end

  test "any other failure raises so the caller retries" do
    @transport.send_answer = [ 503, '{"error":{"status":"UNAVAILABLE"}}' ]

    error = assert_raises(FcmSender::Unavailable) { @sender.deliver("fcm-1", {}) }
    assert_includes error.message, "503"
  end

  test "a bad service account key stops the backend at boot" do
    assert_nil FcmAccount.parse(nil)
    assert_raises(ArgumentError) { FcmAccount.parse('{"project_id":"otto"}') }
    assert_raises(ArgumentError) { FcmAccount.parse("not json") }
  end
end
