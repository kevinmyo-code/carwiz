class Consult < ApplicationRecord
  DAILY_LIMIT = 3
  ANSWER_KEPT_FOR = 7.days
  KEPT_FOR = CallTranscript::KEPT_FOR
  RUNS_FOR = 100.seconds

  belongs_to :install

  scope :answered, -> { where.not(answer: nil) }
  scope :running, -> { where(answer: nil, created_at: RUNS_FOR.ago..) }
  scope :counted, -> { answered.or(running) }
  scope :answer_expired, -> { where(created_at: ...ANSWER_KEPT_FOR.ago).where.not(answer: nil) }
  scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }
end
