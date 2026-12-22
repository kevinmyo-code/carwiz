class CallTranscript < ApplicationRecord
  include DayUploads

  KEPT_FOR = 365.days
  DAILY_LIMIT = 50
  ALL_INSTALLS_DAILY_LIMIT = 2_000
  ALL_INSTALLS_DAILY_BYTES = 25.megabytes
  STORED_BYTES = "pg_column_size(turns) + pg_column_size(log) + pg_column_size(tool_answers) + pg_column_size(tools)"

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)).or(where(started_at: ...(now - KEPT_FOR))) }
end
