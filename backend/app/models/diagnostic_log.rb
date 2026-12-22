class DiagnosticLog < ApplicationRecord
  include DayUploads

  KEPT_FOR = 90.days
  DAILY_LIMIT = 60
  ALL_INSTALLS_DAILY_LIMIT = 20_000
  ALL_INSTALLS_DAILY_BYTES = 50.megabytes
  STORED_BYTES = "pg_column_size(lines)"

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)) }
end
