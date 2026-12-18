module DailyTalkMinutes
  DEFAULT = "30"

  def self.parse(value)
    minutes = Integer(value)
    raise ArgumentError, "DAILY_TALK_MINUTES must be at least 1, got #{minutes}" if minutes < 1
    minutes
  end
end
