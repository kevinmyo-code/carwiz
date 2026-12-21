class DiagnosisOutcome < ApplicationRecord
  KEPT_FOR = CallTranscript::KEPT_FOR
  DAILY_LIMIT = 20
  OTHER = "other"
  TOP = 3
  WAITING = %w[open fixed].freeze
  FIRST_GUESS_VERDICTS = {
    "confirmed" => { true => :right, false => :wrong }.freeze,
    "failed" => { true => :wrong, false => :undecided }.freeze
  }.freeze

  belongs_to :install

  scope :first_seen_on, ->(day) { where(created_at: day.all_day) }
  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)) }

  def first_guess = ranked.first

  def first_guess_verdict
    verdict { FIRST_GUESS_VERDICTS.fetch(result).fetch(fixed == first_guess) }
  end

  def top_three_verdict
    verdict do
      next :undecided unless result == "confirmed"
      ranked.first(TOP).include?(fixed) ? :right : :wrong
    end
  end

  private

  def verdict
    return :waiting if WAITING.include?(result)
    return :undecided if first_guess == OTHER && fixed == OTHER
    yield
  end
end
