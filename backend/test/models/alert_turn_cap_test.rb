require "test_helper"

class AlertTurnCapTest < ActiveSupport::TestCase
  setup do
    @install, = Install.register
    @today = Date.current
  end

  def count(turn_id, cap) = @install.count_turn(turn_id, day: @today, cap:)

  def use_up(cap, limit = cap.limit) = limit.times { count("#{cap.kind}-#{it}", cap) }

  test "an alert turn counts against the alert cap and not the voice limit" do
    assert_equal :counted, count("call-1-2", TurnCap.alert).outcome

    assert_equal 1, @install.turns_on(@today, TurnCap::ALERT)
    assert_equal 0, @install.turns_on(@today)
  end

  test "the alert cap is 30 a day" do
    assert_equal 30, TurnCap.alert.limit
  end

  test "the 30th alert turn is counted and the 31st is refused" do
    use_up(TurnCap.alert, 29)

    assert_equal :counted, count("alert-30", TurnCap.alert).outcome
    refused = count("alert-31", TurnCap.alert)
    assert_equal :refused, refused.outcome
    assert_equal({ alert_turns_today: 30, daily_alert_turn_limit: 30 }, refused.over_limit)
    assert_equal 30, @install.turns_on(@today, TurnCap::ALERT)
  end

  test "alert turns at their cap leave the voice turns open" do
    use_up(TurnCap.alert)

    assert_equal :counted, count("call-1-1", TurnCap.user).outcome
  end

  test "voice turns at their limit leave alert turns open" do
    use_up(TurnCap.user)

    assert_equal :refused, count("call-1-9", TurnCap.user).outcome
    assert_equal :counted, count("call-1-10", TurnCap.alert).outcome
  end

  test "a voice turn refused at the limit names the voice limit" do
    use_up(TurnCap.user)

    limit = Rails.configuration.x.daily_turn_limit
    assert_equal({ turns_today: limit, daily_turn_limit: limit }, count("one-too-many", TurnCap.user).over_limit)
  end

  test "a turn charged again keeps the kind it was first counted as" do
    travel_to Time.utc(2026, 12, 15, 12)
    count("call-1-1", TurnCap.user)
    use_up(TurnCap.user, Rails.configuration.x.daily_turn_limit - 1)
    travel 11.minutes

    assert_equal :refused, count("call-1-1", TurnCap.alert).outcome
    assert_equal 0, @install.turns_on(@today, TurnCap::ALERT)
  end

  test "a free repeat of an alert turn costs nothing, whatever kind it names" do
    count("call-1-2", TurnCap.alert)

    assert_equal :repeated, count("call-1-2", TurnCap.user).outcome
    assert_equal 1, @install.turns_on(@today, TurnCap::ALERT)
    assert_equal 0, @install.turns_on(@today)
  end

  test "only the exact value alert names an alert turn" do
    assert_equal TurnCap::ALERT, TurnCap.of("alert").kind
    [ nil, "", "user", "ALERT", "alerts", "voice" ].each { assert_equal TurnCap::USER, TurnCap.of(it).kind, it.inspect }
  end
end
