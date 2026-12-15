class TurnCap < Data.define(:kind, :limit, :used_key, :limit_key)
  HEADER = "X-Otto-Turn-Kind"
  USER = "user"
  ALERT = "alert"
  ALERT_DAILY_LIMIT = 30

  def self.user = new(kind: USER, limit: Rails.configuration.x.daily_turn_limit, used_key: :turns_today, limit_key: :daily_turn_limit)

  def self.alert = new(kind: ALERT, limit: ALERT_DAILY_LIMIT, used_key: :alert_turns_today, limit_key: :daily_alert_turn_limit)

  def self.of(kind) = kind == ALERT ? alert : user

  def for_turn(counted) = counted.nil? || counted.kind == kind ? self : TurnCap.of(counted.kind)

  def over_limit(used) = { used_key => used, limit_key => limit }
end
