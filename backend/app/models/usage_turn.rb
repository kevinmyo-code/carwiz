class UsageTurn < ApplicationRecord
  FRESH_FOR = 10.minutes
  REQUESTS_PER_TURN = 8
  KEPT_FOR = CallTranscript::KEPT_FOR

  belongs_to :install

  scope :fresh, -> { where(updated_at: FRESH_FOR.ago..) }
  scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }

  def fresh? = updated_at >= FRESH_FOR.ago

  def repeatable? = requests < REQUESTS_PER_TURN && fresh?

  def repeat! = update!(requests: requests + 1)

  def recharge!(today)
    update!(day: today, charges: day == today ? charges + 1 : 1, requests: 1, updated_at: Time.current)
  end
end
