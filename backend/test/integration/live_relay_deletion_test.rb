require "test_helper"

class LiveRelayDeletionTest < RelayTestCase
  SETUP = { setup: { model: "models/gemini-transcribe-live-1" } }.to_json

  def dial(token) = PhoneSocket.new(backend_url(LIVE).sub("http", "ws"), "Authorization" => "Bearer #{token}")

  def delete_install(token) = relay(Net::HTTP::Delete, "/install", "Authorization" => "Bearer #{token}")

  def relaying(phone)
    assert phone.opened?
    phone.say(SETUP)
    assert_equal SETUP, @gemini.live_in.pop(timeout: 5)
  end

  def deleted_after_admission(token)
    refusal = RelayAdmission.instance_method(:refusal)
    test = self
    RelayAdmission.define_method(:refusal) do |leg|
      refusal.bind_call(self, leg).tap { test.delete_install(token) if leg == :live }
    end
    yield
  ensure
    RelayAdmission.define_method(:refusal, refusal)
  end

  def upgrade_once(token)
    uri = URI(backend_url(LIVE))
    Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S, max_retries: 0) { it.request(Net::HTTP::Get.new(uri, upgrade_headers(token))) }
  rescue EOFError => e
    e
  end

  test "deleting the install closes its open speech socket and Gemini's" do
    token = register
    phone = dial(token)
    relaying(phone)

    assert_equal "204", delete_install(token).code

    assert_equal LiveRelay::NOT_ALLOWED, phone.closes.pop(timeout: 5)
    assert_equal LiveRelay::NOT_ALLOWED, @gemini.live_closed.pop(timeout: 5)
  ensure
    phone&.hang_up
  end

  test "the closed socket logs that its install was deleted" do
    log = capture_log do |io|
      token = register
      phone = dial(token)
      relaying(phone)
      delete_install(token)
      eventually { io.string.include?("gemini_relay leg=live") }
    ensure
      phone&.hang_up
    end

    assert_match(/gemini_relay leg=live .*close=#{LiveRelay::NOT_ALLOWED} .*reclaimed=install_deleted/, log)
  end

  test "a socket admitted just before its install is deleted is unauthorized and Gemini hears nothing" do
    token = register

    response = deleted_after_admission(token) { upgrade_once(token) }

    assert_equal "401", response.try(:code), response.inspect
    assert @gemini.requests.empty?
  end

  test "deleting one install leaves another install's speech socket open" do
    deleted_token = register
    kept_token = register
    deleted = dial(deleted_token)
    kept = dial(kept_token)
    relaying(deleted)
    relaying(kept)

    delete_install(deleted_token)

    assert_equal LiveRelay::NOT_ALLOWED, deleted.closes.pop(timeout: 5)
    assert_nil kept.closes.pop(timeout: 0.5)
    kept.say(SETUP)
    assert_equal SETUP, @gemini.live_in.pop(timeout: 5)
  ensure
    [ deleted, kept ].compact.each(&:hang_up)
  end
end
