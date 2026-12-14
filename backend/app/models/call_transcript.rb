class CallTranscript < ApplicationRecord
  KEPT_FOR = 365.days

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)).or(where(started_at: ...(now - KEPT_FOR))) }
end
