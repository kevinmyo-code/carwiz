TalkAllowance = Data.define(:used_s, :limit_minutes, :day) do
  def self.of(install, day:) = new(used_s: install.talk_seconds_on(day), limit_minutes: Rails.configuration.x.daily_talk_minutes, day:)

  def self.resets_at(day) = (day + 1).in_time_zone("UTC").iso8601

  def used_up? = used_s >= limit_minutes * 60

  def bookable_s = limit_minutes * 60 + VoiceKeys::VALID_FOR.to_i - used_s

  def usage = { talk_seconds_today: used_s, daily_talk_minutes: limit_minutes, resets_at: TalkAllowance.resets_at(day) }
end
