module AdvisoryLock
  def self.try_hold(name)
    ActiveRecord::Base.transaction do
      sql = ActiveRecord::Base.sanitize_sql_array([ "SELECT pg_try_advisory_xact_lock(hashtextextended(?, 0))", name ])
      next :busy unless ActiveRecord::Base.connection.select_value(sql)
      yield
    end
  end
end
