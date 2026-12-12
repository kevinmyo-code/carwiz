class UsageTurn < ApplicationRecord
  FRESH_FOR = 10.minutes
  REQUESTS_PER_TURN = 8

  belongs_to :install

  scope :fresh, -> { where(updated_at: FRESH_FOR.ago..) }

  def repeatable? = requests < REQUESTS_PER_TURN && updated_at >= FRESH_FOR.ago
end
