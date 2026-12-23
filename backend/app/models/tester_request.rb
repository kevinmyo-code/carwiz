class TesterRequest < ApplicationRecord
  KEPT_FOR = 365.days
  MOST = 2_000

  scope :expired, ->(now = Time.current) { where(asked_at: ...(now - KEPT_FOR)) }

  def self.keep(answers)
    return false if where.not(email: answers.fetch(:email)).count >= MOST
    upsert({ **answers, asked_at: Time.current }, unique_by: :email)
    true
  end
end
