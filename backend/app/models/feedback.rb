class Feedback < ApplicationRecord
  include DayUploads
  include SealedColumns

  KEPT_FOR = 180.days
  DAILY_LIMIT = 10
  ALL_INSTALLS_DAILY_LIMIT = 200
  ALL_INSTALLS_DAILY_BYTES = 3.megabytes
  STORED_BYTES = "pg_column_size(summary) + pg_column_size(user_said) + COALESCE(pg_column_size(turn_marks), 0)"

  seals :summary, :user_said

  alias_attribute :uploaded_at, :created_at

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(created_at: ...(now - KEPT_FOR)) }
  scope :unfiled, -> { where(github_issue: nil) }
end
