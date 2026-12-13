module AdvisoryLock
  def self.hold(name)
    ActiveRecord::Base.transaction do
      ActiveRecord::Base.connection.execute(ActiveRecord::Base.sanitize_sql_array([ "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", name ]))
      yield
    end
  end
end
