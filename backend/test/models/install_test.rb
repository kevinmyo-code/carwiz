require "test_helper"

class InstallTest < ActiveSupport::TestCase
  test "one id repeated 100 times spends a daily turn for each 8 requests" do
    install, = Install.register

    outcomes = 100.times.map { install.count_turn("call-1", day: Date.current, cap: TurnCap.alert.with(limit: 100)).outcome }

    assert_not_includes outcomes, :refused
    assert_equal (100.0 / UsageTurn::REQUESTS_PER_TURN).ceil, install.turns_on(Date.current, TurnCap::ALERT)
  end

  test "one id repeated over ten-minute gaps spends a daily turn for each gap" do
    travel_to Time.utc(2026, 12, 12, 12)
    install, = Install.register

    outcomes = 5.times.map do
      travel 11.minutes
      install.count_turn("call-1", day: Date.current, cap: TurnCap.alert.with(limit: 100)).outcome
    end

    assert_equal [ :counted, :recharged, :recharged, :recharged, :recharged ], outcomes
    assert_equal 5, install.turns_on(Date.current, TurnCap::ALERT)
  end

  test "a voice key refused at the all installs cap leaves the install's count unchanged" do
    install, = Install.register
    VoiceKeyDay.take(Date.current, limit: TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT) until VoiceKeyDay.used_up?(Date.current)

    count = install.take_voice_key(day: Date.current)

    assert_equal [ :all_installs_limit, 0 ], [ count.outcome, count.used ]
  end
end
