class AccountStop < ApplicationRecord
  REPEATS_AFTER = 24.hours

  scope :due, -> { where(filed_at: nil).or(where(filed_at: ..REPEATS_AFTER.ago)) }

  def self.file_when_due(service:, reason:)
    insert({ service:, reason: }, unique_by: %i[service reason])
    transaction do
      stop = due.lock("FOR UPDATE SKIP LOCKED").find_by(service:, reason:)
      stop && yield.tap { stop.update!(filed_at: Time.current) }
    end
  end
end
