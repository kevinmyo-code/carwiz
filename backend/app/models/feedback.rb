class Feedback < ApplicationRecord
  KEPT_FOR = 180.days

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(created_at: ...(now - KEPT_FOR)) }
end
