module AdvisoryLock
  def self.try_hold(name)
    ActiveRecord::Base.with_connection do |connection|
      next :busy unless ask(connection, "pg_try_advisory_lock", name)
      begin
        yield
      ensure
        ask(connection, "pg_advisory_unlock", name)
      end
    end
  end

  def self.ask(connection, function, name)
    connection.uncached { connection.select_value("SELECT #{function}(hashtextextended(#{connection.quote(name)}, 0))") }
  end
  private_class_method :ask
end
