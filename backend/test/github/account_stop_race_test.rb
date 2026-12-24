require "test_helper"

class AccountStopRaceTest < ActiveSupport::TestCase
  self.use_transactional_tests = false

  teardown { AccountStop.delete_all }

  def github(&) = Object.new.tap { |issues| issues.define_singleton_method(:open) { |_| yield } }

  def report(issues) = AccountStopFiling.report(AccountStopNotice::ANTHROPIC_CREDITS, issues)

  def in_another_connection(&) = Thread.new { ApplicationRecord.connection_pool.with_connection(&) }

  test "while GitHub answers one report, another opens no second issue and does not wait" do
    opened = Thread::Queue.new
    asked, answer = Thread::Queue.new, Thread::Queue.new
    first = in_another_connection { report(github { opened << 1; asked << true; answer.pop }) }
    asked.pop

    second = in_another_connection { report(github { opened << 2; 18 }) }

    assert second.join(5), "the second report waited for GitHub"
    answer << 17
    first.join
    assert_equal [ 1, true ], [ opened.size, AccountStop.sole.filed_at.present? ]
  end
end
