class VoiceTalk < ApplicationRecord
  LONGEST_S = 1.day.to_i
  KEPT_FOR = CallTranscript::KEPT_FOR

  scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }

  belongs_to :install
end
