require "test_helper"

class DistilTurnRelayTest < RelayTestCase
  BODY = { contents: [ { role: "user", parts: [ { text: "the user said the car shakes above 60" } ] } ] }.to_json

  def distil_headers(token, turn: "distil-1765800000000") = headers(token, turn:).merge(TurnCap::HEADER => TurnCap::DISTIL)

  def answer
    @gemini.reply do |out|
      out.head(200)
      out.chunk("data: #{{ text: "{}" }.to_json}\n\n")
      out.finish
    end
  end

  def use_up_distils(token)
    install = Install.authenticate(token)
    TurnCap::DISTIL_DAILY_LIMIT.times { install.usage_turns.create!(turn_id: "distil-#{it}", day: Date.current, kind: TurnCap::DISTIL) }
  end

  def used(token, kind = TurnCap::USER) = Install.authenticate(token).turns_on(Date.current, kind)

  test "a distil is relayed at the voice limit and counts only as a distil" do
    token = register
    use_up_today(token)
    answer

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), distil_headers(token), BODY)

    assert_equal "200", response.code
    assert_equal 1, used(token, TurnCap::DISTIL)
    assert_equal Rails.configuration.x.daily_turn_limit, used(token)
    assert_equal 0, used(token, TurnCap::ALERT)
  end

  test "a distil past the distil cap gets 429 with the distil numbers only, and Gemini hears nothing" do
    token = register
    use_up_distils(token)

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), distil_headers(token), BODY)

    assert_equal "429", response.code
    assert_equal({ "distils_today" => 20, "daily_distil_limit" => 20 }, JSON.parse(response.body))
    assert @gemini.requests.empty?
  end

  test "a voice turn and an alert turn are relayed when the distil cap is spent" do
    token = register
    use_up_distils(token)
    answer

    assert_equal "200", relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1-1"), BODY).code
    @gemini.requests.pop(timeout: 5)
    answer
    alert = headers(token, turn: "call-1-alert-1").merge(TurnCap::HEADER => TurnCap::ALERT)
    assert_equal "200", relay(Net::HTTP::Post, stream_path(TEXT_MODEL), alert, BODY).code
  end

  test "the live leg is open when the distil cap is spent" do
    token = register
    use_up_distils(token)

    assert_nil RelayAdmission.new(Install.authenticate(token), nil, nil).refusal(:live)
  end

  test "speech named as a distil gets 400, counts nothing, and Gemini hears nothing" do
    token = register

    response = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), distil_headers(token), BODY)

    assert_equal "400", response.code
    assert_equal({ "error" => "a distil has no speech" }, JSON.parse(response.body))
    assert_equal 0, used(token, TurnCap::DISTIL)
    assert_equal 0, used(token)
    assert @gemini.requests.empty?
  end
end
