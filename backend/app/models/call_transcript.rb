class CallTranscript < ApplicationRecord
  KEPT_FOR = 365.days
  DAILY_LIMIT = 50
  ALL_INSTALLS_DAILY_LIMIT = 2_000

  belongs_to :install

  scope :uploaded_on, ->(day) { where(uploaded_at: day.all_day) }
  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)).or(where(started_at: ...(now - KEPT_FOR))) }

  def self.all_installs_full?(day) = uploaded_on(day).count >= ALL_INSTALLS_DAILY_LIMIT
end
