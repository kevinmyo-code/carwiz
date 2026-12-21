require "test_helper"

class AlertTurnCapTest < ActiveSupport::TestCase
  setup do
    @install, = Install.register
    @today = Date.current
  end

  def count(turn_id, cap = TurnCap.alert) = @install.count_turn(turn_id, day: @today, cap:)

  test "the alert cap is 30 a day" do
    assert_equal 30, TurnCap.alert.limit
  end

  test "the 30th alert turn is counted and the 31st is refused" do
    29.times { count("alert-#{it}") }

    assert_equal :counted, count("alert-30").outcome
    refused = count("alert-31")
    assert_equal :refused, refused.outcome
    assert_equal({ alert_turns_today: 30, daily_alert_turn_limit: 30 }, refused.usage)
    assert_equal 30, @install.turns_on(@today, TurnCap::ALERT)
  end

  test "alert turns at their cap leave voice keys open" do
    30.times { count("alert-#{it}") }

    assert_equal :counted, count("voice-key-1", TurnCap.voice_key).outcome
  end

  test "a turn id already counted as another kind is refused and counts nothing" do
    count("voice-key-1", TurnCap.voice_key)

    assert_raises(TurnCap::OtherKind) { count("voice-key-1") }
    assert_equal 0, @install.turns_on(@today, TurnCap::ALERT)
  end
end
