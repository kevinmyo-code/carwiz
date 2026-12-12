require "test_helper"

class LiveRelayTest < RelayTestCase
  SETUP = { setup: { model: "models/gemini-transcribe-live-1" } }.to_json
  OLD_SETUP = { setup: { model: "models/gemini-3.5-transcribe-live" } }.to_json
  AUDIO = { realtimeInput: { audio: { data: "AAAA" } } }.to_json

  def dial(token) = PhoneSocket.new(backend_url(LIVE).sub("http", "ws"), "Authorization" => "Bearer #{token}")

  test "speech to text frames pass both ways and the close reaches the phone" do
    phone = dial(register)

    assert phone.opened?
    phone.say(SETUP)
    assert_equal SETUP, @gemini.live_in.pop(timeout: 5)
    @gemini.live_send({ setupComplete: {} }.to_json)
    assert_equal({ setupComplete: {} }.to_json, phone.messages.pop(timeout: 5))
    phone.say(AUDIO)
    assert_equal AUDIO, @gemini.live_in.pop(timeout: 5)
    @gemini.live_close(1000, "done")
    assert_equal 1000, phone.closes.pop(timeout: 5)
  ensure
    phone&.hang_up
  end

  test "Gemini's socket gets the key and never the install token" do
    phone = dial(register)

    assert phone.opened?
    handshake = @gemini.requests.pop(timeout: 5)
    assert_equal "#{GeminiAllowlist::LIVE_PATH}?key=test-gemini-key", handshake.target
    assert_nil handshake.headers["authorization"]
  ensure
    phone&.hang_up
  end

  test "a phone not yet updated may still set up the previous model" do
    phone = dial(register)

    assert phone.opened?
    phone.say(OLD_SETUP)
    assert_equal OLD_SETUP, @gemini.live_in.pop(timeout: 5)
  ensure
    phone&.hang_up
  end

  test "a setup for another model closes the socket before Gemini hears it" do
    phone = dial(register)

    assert phone.opened?
    phone.say({ setup: { model: "models/gemini-9-ultra" } }.to_json)
    assert_equal 1008, phone.closes.pop(timeout: 5)
    assert_nil @gemini.live_in.pop(timeout: 0.5)
  ensure
    phone&.hang_up
  end

  test "the phone hanging up closes Gemini's socket" do
    phone = dial(register)

    assert phone.opened?
    phone.say(SETUP)
    @gemini.live_in.pop(timeout: 5)
    phone.hang_up
    refute_nil @gemini.live_closed.pop(timeout: 5)
  end

  test "a socket without a known install token is refused before Gemini hears of it" do
    register

    assert_equal "401", relay(Net::HTTP::Get, LIVE, upgrade_headers(nil)).code
    assert_equal "401", relay(Net::HTTP::Get, LIVE, upgrade_headers("not-a-token")).code
    assert @gemini.requests.empty?
  end

  test "a socket past the daily limit gets 429" do
    token = register
    use_up_today(token)

    assert_equal "429", relay(Net::HTTP::Get, LIVE, upgrade_headers(token)).code
    assert @gemini.requests.empty?
  end

  test "a third speech socket closes the install's oldest so at most two stay open" do
    token = register
    phones = Array.new(LiveSlots::PER_INSTALL) { dial(token).tap { assert it.opened? } }

    newest = dial(token)

    assert newest.opened?
    refute_nil phones.first.closes.pop(timeout: 5)
    assert_equal LiveRelay::GONE, @gemini.live_closed.pop(timeout: 5)
    assert_nil phones.last.closes.pop(timeout: 0.5)
  ensure
    [ *phones, newest ].compact.each(&:hang_up)
  end

  test "a phone that vanished twice without a close can still open a speech socket" do
    token = register
    vanished = Array.new(LiveSlots::PER_INSTALL) { dial(token) }
    assert vanished.all?(&:opened?)
    vanished.each(&:go_silent)

    phone = dial(token)

    assert phone.opened?
  ensure
    [ *vanished, phone ].compact.each(&:hang_up)
  end

  test "a quiet phone that answers pings keeps its speech socket past the silence limit" do
    phone = dial(register)
    assert phone.opened?

    sleep Rails.configuration.x.speech_socket_silent_s * 2
    phone.say(SETUP)

    assert_equal SETUP, @gemini.live_in.pop(timeout: 5)
    assert phone.closes.empty?
  ensure
    phone&.hang_up
  end

  test "a phone that answers no ping loses its speech socket and Gemini's" do
    log = capture_log do |io|
      phone = dial(register)
      assert phone.opened?
      phone.say(SETUP)
      @gemini.live_in.pop(timeout: 5)

      phone.go_silent

      assert_equal LiveRelay::GONE, @gemini.live_closed.pop(timeout: 5)
      eventually { io.string.include?("gemini_relay leg=live") }
    ensure
      phone&.hang_up
    end

    assert_match(/gemini_relay leg=live .*close=#{LiveRelay::GONE} .*reclaimed=phone_silent/, log)
  end

  test "the speech socket logs its timing and none of its audio or words" do
    sentinel = "sentinel-#{SecureRandom.hex(8)}"

    log = capture_log do |io|
      phone = dial(register)
      assert phone.opened?
      phone.say(SETUP)
      phone.say({ realtimeInput: { audio: { data: sentinel } } }.to_json)
      @gemini.live_in.pop(timeout: 5)
      assert_includes @gemini.live_in.pop(timeout: 5), sentinel
      @gemini.live_send({ serverContent: { inputTranscription: { text: sentinel } } }.to_json)
      assert_includes phone.messages.pop(timeout: 5), sentinel
      @gemini.live_close(1000, "done")
      phone.closes.pop(timeout: 5)
      eventually { io.string.include?("gemini_relay leg=live") }
    ensure
      phone&.hang_up
    end

    assert_match(/gemini_relay leg=live .*upstream_ms=\d+ .*close=1000/, log)
    refute_includes log, sentinel
    refute_includes log, "test-gemini-key"
  end

  test "a socket Gemini refuses reaches the phone as a bad gateway" do
    @gemini.refuse_live(403)

    assert_equal "502", relay(Net::HTTP::Get, LIVE, upgrade_headers(register)).code
  end
end
