require "test_helper"

class VoiceKeyDayTest < ActiveSupport::TestCase
  self.use_transactional_tests = false

  teardown { VoiceKeyDay.delete_all }

  test "a day takes keys up to its limit and refuses the next" do
    day = Date.new(2026, 12, 18)

    taken = 4.times.map { VoiceKeyDay.take(day, limit: 3) }

    assert_equal [ true, true, true, false ], taken
    assert_equal 3, VoiceKeyDay.minted_on(day)
  end

  test "each day counts on its own" do
    VoiceKeyDay.take(Date.new(2026, 12, 18), limit: 1)

    assert VoiceKeyDay.take(Date.new(2026, 12, 19), limit: 1)
  end

  test "keys taken at the same moment never pass the limit" do
    day = Date.new(2026, 12, 18)
    start = Thread::Queue.new

    takers = 8.times.map do
      Thread.new do
        start.pop
        VoiceKeyDay.take(day, limit: 5)
      end
    end
    8.times { start << :go }

    assert_equal 5, takers.map(&:value).count(true)
    assert_equal 5, VoiceKeyDay.minted_on(day)
  end
end
