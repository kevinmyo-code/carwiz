require "test_helper"

class DistilTurnCapTest < ActiveSupport::TestCase
  setup do
    @install, = Install.register
    @today = Date.current
  end

  def count(turn_id, cap) = @install.count_turn(turn_id, day: @today, cap:)

  def use_up(cap, limit = cap.limit) = limit.times { count("#{cap.kind}-#{it}", cap) }

  test "the distil cap is 20 a day" do
    assert_equal 20, TurnCap.distil.limit
  end

  test "a distil counts against the distil cap and neither the voice limit nor the alert cap" do
    assert_equal :counted, count("distil-1765800000000", TurnCap.distil).outcome

    assert_equal 1, @install.turns_on(@today, TurnCap::DISTIL)
    assert_equal 0, @install.turns_on(@today)
    assert_equal 0, @install.turns_on(@today, TurnCap::ALERT)
  end

  test "the 20th distil is counted and the 21st is refused with the distil numbers" do
    use_up(TurnCap.distil, 19)

    assert_equal :counted, count("distil-20", TurnCap.distil).outcome
    refused = count("distil-21", TurnCap.distil)
    assert_equal :refused, refused.outcome
    assert_equal({ distils_today: 20, daily_distil_limit: 20 }, refused.usage)
    assert_equal 20, @install.turns_on(@today, TurnCap::DISTIL)
  end

  test "distils at their cap leave voice and alert turns open" do
    use_up(TurnCap.distil)

    assert_equal :counted, count("call-1-1", TurnCap.user).outcome
    assert_equal :counted, count("call-1-alert-1", TurnCap.alert).outcome
  end

  test "voice and alert turns at their caps leave the distil open" do
    use_up(TurnCap.user)
    use_up(TurnCap.alert)

    assert_equal :counted, count("distil-1", TurnCap.distil).outcome
  end

  test "the next day the distil cap is open again" do
    travel_to Time.utc(2026, 12, 15, 12)
    @today = Date.current
    use_up(TurnCap.distil)
    travel 1.day

    assert_equal :counted, @install.count_turn("distil-next-day", day: Date.current, cap: TurnCap.distil).outcome
  end

  test "a distil tried again after 10 minutes is charged again" do
    travel_to Time.utc(2026, 12, 15, 12)
    @today = Date.current
    count("distil-1", TurnCap.distil)
    travel 11.minutes

    assert_equal :recharged, count("distil-1", TurnCap.distil).outcome
    assert_equal 2, @install.turns_on(@today, TurnCap::DISTIL)
  end

  test "only the exact value distil names a distil" do
    assert_equal TurnCap::DISTIL, TurnCap.of("distil").kind
    [ nil, "", "user", "DISTIL", "distill", "distils" ].each { assert_equal TurnCap::USER, TurnCap.of(it).kind, it.inspect }
  end
end
