class Consult < ApplicationRecord
  DAILY_LIMIT = 3
  KEPT_FOR = 7.days

  belongs_to :install

  scope :answered, -> { where.not(answer: nil) }
  scope :kept, -> { where(created_at: KEPT_FOR.ago..) }
  scope :expired, -> { where(created_at: ...KEPT_FOR.ago) }
end
