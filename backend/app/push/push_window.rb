module PushWindow
  DAYTIME_HOURS = 8...21
  PER_LOCAL_DAY = 1
  PER_WEEK = 3
  WEEK = 7.days
  SKIPS_WEEKLY_CAP = %w[recall].freeze

  module_function

  def open?(registration, kind, now)
    local = now.in_time_zone(registration.time_zone)
    return false unless DAYTIME_HOURS.cover?(local.hour)
    sends = PushSend.where(install_id: registration.install_id)
    return false if sends.where(sent_at: local.beginning_of_day..).count >= PER_LOCAL_DAY
    SKIPS_WEEKLY_CAP.include?(kind) || sends.where(sent_at: (now - WEEK)..).count < PER_WEEK
  end
end
