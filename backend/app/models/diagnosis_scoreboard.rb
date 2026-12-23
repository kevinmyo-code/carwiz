class DiagnosisScoreboard
  QUOTABLE_AT = 30
  OPEN_FOR = 90.days
  FAMILY_CHARS = 3
  UNKNOWN_CAR = "Unknown car"

  def initialize(outcomes, today:)
    @outcomes = outcomes.order(:created_at, :id).to_a
    @today = today
  end

  def to_h
    {
      first_guess: score(outcomes.map(&:first_guess_verdict)),
      top_three: score(outcomes.map(&:top_three_verdict)),
      left_out:,
      by_car: scores_by { [ car_name(it) ] },
      by_problem: scores_by { problems(it) },
      waiting: waiting.size,
      quotable_at: QUOTABLE_AT
    }
  end

  def open_cases
    waiting.map do |outcome|
      opened_on = outcome.created_at.to_date
      {
        car: car_name(outcome),
        codes: outcome.codes,
        symptom: outcome.symptom,
        first_guess: outcome.first_guess,
        result: outcome.result,
        fixed: outcome.fixed,
        driver_says_fixed: outcome.proof == "driver",
        grade: outcome.earned_grade,
        opened_on: opened_on.iso8601,
        days_open: (today - opened_on).to_i
      }
    end
  end

  private

  attr_reader :outcomes, :today

  def waiting = outcomes.select { it.waiting? && it.uploaded_at >= OPEN_FOR.ago }

  def score(verdicts)
    right = verdicts.count(:right)
    { right:, decided: right + verdicts.count(:wrong) }
  end

  def left_out
    grades = outcomes.reject(&:waiting?).map(&:earned_grade)
    DiagnosisOutcome::LEFT_OUT_GRADES.to_h { [ it, grades.count(it) ] }
  end

  def scores_by
    named = outcomes.flat_map { |outcome| yield(outcome).map { |name| [ name, outcome.first_guess_verdict ] } }
    scores = named.group_by(&:first).map { |name, pairs| { name:, **score(pairs.map(&:last)) } }
    scores.select { it[:decided].positive? }.sort_by { [ -it[:decided], it[:name] ] }
  end

  def problems(outcome)
    outcome.codes.empty? ? [ outcome.symptom ] : outcome.codes.map { it.first(FAMILY_CHARS).upcase }.uniq
  end

  def car_name(outcome)
    year, make, model = outcome.car.values_at("year", "make", "model")
    make.present? ? [ year, make, model.presence ].compact.join(" ") : UNKNOWN_CAR
  end
end
