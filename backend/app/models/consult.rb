class Consult < ApplicationRecord
  DAILY_LIMIT = 3
  KEPT_FOR = 7.days
  RUNS_FOR = 60.seconds

  belongs_to :install

  scope :answered, -> { where.not(answer: nil) }
  scope :running, -> { where(answer: nil, created_at: RUNS_FOR.ago..) }
  scope :counted, -> { answered.or(running) }
  scope :expired, -> { where(created_at: ...KEPT_FOR.ago).where.not(answer: nil) }
end
