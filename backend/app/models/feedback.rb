class Feedback < ApplicationRecord
  include SealedColumns

  KEPT_FOR = 180.days
  DAILY_LIMIT = 10

  seals :summary, :user_said

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(created_at: ...(now - KEPT_FOR)) }
  scope :on, ->(day) { where(created_at: day.all_day) }
  scope :unfiled, -> { where(github_issue: nil) }
end
