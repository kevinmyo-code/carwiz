require "test_helper"

class LiveRelayTest < RelayTestCase
  SETUP = { setup: { model: "models/#{GeminiAllowlist::LIVE_MODEL}" } }.to_json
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

  test "a socket Gemini refuses reaches the phone as a bad gateway" do
    @gemini.refuse_live(403)

    assert_equal "502", relay(Net::HTTP::Get, LIVE, upgrade_headers(register)).code
  end
end
