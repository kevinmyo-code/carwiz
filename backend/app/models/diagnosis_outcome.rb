class DiagnosisOutcome < ApplicationRecord
  KEPT_FOR = CallTranscript::KEPT_FOR
  DAILY_LIMIT = 20

  belongs_to :install

  scope :uploaded_on, ->(day) { where(uploaded_at: day.all_day) }
  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)) }
end
