module LockRace
  def lock_waits = ApplicationRecord.uncached { ApplicationRecord.connection.select_value("SELECT COUNT(*) FROM pg_locks WHERE NOT granted") }

  def while_uncommitted(first, second)
    ApplicationRecord.transaction do
      first.call
      Thread.new { ApplicationRecord.connection_pool.with_connection { second.call } }.tap do
        deadline = 5.seconds.from_now
        sleep 0.01 until lock_waits.positive? || Time.current > deadline
        assert lock_waits.positive?, "the second did not wait for the first"
      end
    end.value
  end
end
