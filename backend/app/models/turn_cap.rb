class TurnCap < Data.define(:kind, :limit, :used_key, :limit_key)
  HEADER = "X-Otto-Turn-Kind"
  USER = "user"
  ALERT = "alert"
  DISTIL = "distil"
  VOICE_KEY = "voice_key"
  ALERT_DAILY_LIMIT = 30
  DISTIL_DAILY_LIMIT = 20
  VOICE_KEY_DAILY_LIMIT = 48
  ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT = 500

  def self.user = new(kind: USER, limit: Rails.configuration.x.daily_turn_limit, used_key: :turns_today, limit_key: :daily_turn_limit)

  def self.alert = new(kind: ALERT, limit: ALERT_DAILY_LIMIT, used_key: :alert_turns_today, limit_key: :daily_alert_turn_limit)

  def self.distil = new(kind: DISTIL, limit: DISTIL_DAILY_LIMIT, used_key: :distils_today, limit_key: :daily_distil_limit)

  def self.voice_key = new(kind: VOICE_KEY, limit: VOICE_KEY_DAILY_LIMIT, used_key: :voice_keys_today, limit_key: :daily_voice_key_limit)

  def self.of(kind)
    case kind
    when ALERT then alert
    when DISTIL then distil
    else user
    end
  end

  def for_turn(counted) = counted.nil? || counted.kind == kind ? self : TurnCap.of(counted.kind)

  def usage(used) = { used_key => used, limit_key => limit }
end
