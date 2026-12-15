require "test_helper"

class AlertTurnRelayTest < RelayTestCase
  BODY = { contents: [ { role: "user", parts: [ { text: "the engine is overheating" } ] } ] }.to_json

  def alert_headers(token, turn: "call-1-2", kind: TurnCap::ALERT) = headers(token, turn:).merge(TurnCap::HEADER => kind)

  def answer(text)
    @gemini.reply do |out|
      out.head(200)
      out.chunk("data: #{{ text: }.to_json}\n\n")
      out.finish
    end
  end

  def use_up_alerts(token)
    install = Install.authenticate(token)
    TurnCap::ALERT_DAILY_LIMIT.times { install.usage_turns.create!(turn_id: "alert-#{it}", day: Date.current, kind: TurnCap::ALERT) }
  end

  def used(token, kind = TurnCap::USER) = Install.authenticate(token).turns_on(Date.current, kind)

  test "an alert turn is relayed at the voice limit and counts only as an alert" do
    token = register
    use_up_today(token)
    answer("hot")

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), alert_headers(token), BODY)

    assert_equal "200", response.code
    assert_equal 1, used(token, TurnCap::ALERT)
    assert_equal Rails.configuration.x.daily_turn_limit, used(token)
  end

  test "an alert turn past the alert cap gets 429 that does not name the voice limit, and Gemini hears nothing" do
    token = register
    use_up_alerts(token)

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), alert_headers(token), BODY)

    assert_equal "429", response.code
    assert_equal({ "alert_turns_today" => 30, "daily_alert_turn_limit" => 30 }, JSON.parse(response.body))
    assert @gemini.requests.empty?
  end

  test "a voice turn is relayed when the alert cap is spent" do
    token = register
    use_up_alerts(token)
    answer("hi")

    assert_equal "200", relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1-1"), BODY).code
  end

  test "speech rides the alert turn the model leg counted with no second charge" do
    token = register
    answer("hot")
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), alert_headers(token), BODY)
    @gemini.requests.pop(timeout: 5)
    use_up_alerts(token)
    answer("audio")

    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), alert_headers(token), BODY)

    assert_equal "200", spoken.code
    assert_equal 31, used(token, TurnCap::ALERT)
    assert_equal 0, used(token)
  end

  test "speech on an alert turn never counted counts it as an alert" do
    token = register
    use_up_today(token)
    answer("audio")

    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), alert_headers(token), BODY)

    assert_equal "200", spoken.code
    assert_equal 1, used(token, TurnCap::ALERT)
  end

  test "speech on a new alert turn past the alert cap gets 429 and Gemini hears nothing" do
    token = register
    use_up_alerts(token)

    response = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), alert_headers(token), BODY)

    assert_equal "429", response.code
    assert @gemini.requests.empty?
  end

  test "an unknown kind is a voice turn and meets the voice limit" do
    token = register
    use_up_today(token)

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), alert_headers(token, kind: "Alert"), BODY)

    assert_equal "429", response.code
    assert_equal Rails.configuration.x.daily_turn_limit, JSON.parse(response.body)["daily_turn_limit"]
    assert_equal 0, used(token, TurnCap::ALERT)
    assert @gemini.requests.empty?
  end
end
