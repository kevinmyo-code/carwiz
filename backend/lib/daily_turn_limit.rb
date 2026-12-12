module DailyTurnLimit
  def self.parse(value)
    limit = Integer(value)
    raise ArgumentError, "DAILY_TURN_LIMIT must be at least 1, got #{limit}" if limit < 1
    limit
  end
end
