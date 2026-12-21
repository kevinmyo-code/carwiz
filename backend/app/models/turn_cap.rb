class TurnCap < Data.define(:kind, :limit, :used_key, :limit_key)
  ALERT = "alert"
  VOICE_KEY = "voice_key"
  ALERT_DAILY_LIMIT = 30
  VOICE_KEY_DAILY_LIMIT = 48
  ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT = 500

  OtherKind = Class.new(StandardError)

  def self.alert = new(kind: ALERT, limit: ALERT_DAILY_LIMIT, used_key: :alert_turns_today, limit_key: :daily_alert_turn_limit)

  def self.voice_key = new(kind: VOICE_KEY, limit: VOICE_KEY_DAILY_LIMIT, used_key: :voice_keys_today, limit_key: :daily_voice_key_limit)

  def usage(used) = { used_key => used, limit_key => limit }
end
