class Consult < ApplicationRecord
  include SealedColumns

  DAILY_LIMIT = 3
  ANSWER_KEPT_FOR = 7.days
  KEPT_FOR = CallTranscript::KEPT_FOR
  RUNS_FOR = 60.seconds

  seals :answer, :sources

  belongs_to :install

  scope :answered, -> { where.not(answer: nil) }
  scope :running, -> { where(answer: nil, failed: false, created_at: RUNS_FOR.ago..) }
  scope :answer_expired, -> { where(created_at: ...ANSWER_KEPT_FOR.ago).where.not(answer: nil, findings_hmac: nil) }
  scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }

  def self.clear_expired_answers = answer_expired.update_all(answer: nil, sources: nil, findings_hmac: nil)

  def settle
    yield.tap { update!(answer: it.text, sources: it.sources) }
  rescue StandardError => e
    ConsultRun.billed?(e) ? update_columns(failed: true) : give_back!
    raise
  end

  private

  def give_back!
    transaction do
      ConsultDay.give_back(day)
      delete
    end
  end
end
