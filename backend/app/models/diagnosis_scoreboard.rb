class DiagnosisScoreboard
  QUOTABLE_AT = 30
  OPEN_FOR = 90.days
  FAMILY_CHARS = 3
  UNKNOWN_PROBLEM = "unknown"
  WRONG_GUESSES_LISTED = 100

  def initialize(today:)
    @today = today
  end

  def to_h
    {
      first_guess: score(scorable_by_code.map(&:first_guess_verdict)),
      top_three: score(scorable_by_code.map(&:top_three_verdict)),
      left_out:,
      by_car: scores_by(scorable_by_car) { [ it.car_name ] },
      by_problem: scores_by(scorable_by_code) { problems(it) },
      by_version:,
      waiting: waiting.size,
      quotable_at: QUOTABLE_AT
    }
  end

  def open_cases
    waiting.map do |repair_case|
      opened_on = repair_case.first_sent_at.to_date
      guess_and_repair(repair_case).merge(
        driver_says_fixed: repair_case.proof == "driver",
        grade: repair_case.earned_grade,
        opened_on: opened_on.iso8601,
        days_open: (today - opened_on).to_i
      )
    end
  end

  def wrong_guesses
    wrong = checkable.select { it.first_guess_verdict == :wrong }
    wrong.max_by(WRONG_GUESSES_LISTED, &:last_sent_at).map do |repair_case|
      guess_and_repair(repair_case).merge(guess_version: repair_case.guess_version, transcript_id: repair_case.transcript_id)
    end
  end

  private

  attr_reader :today

  def guess_and_repair(repair_case)
    {
      car: repair_case.car_name,
      codes: repair_case.codes,
      symptom: repair_case.symptom,
      first_guess: repair_case.first_guess,
      result: repair_case.result,
      fixed: repair_case.fixed
    }
  end

  def scorable_by_code = @scorable_by_code ||= cases_allowing("score_by_code")

  def scorable_by_car = @scorable_by_car ||= cases_allowing("score_by_car")

  def checkable = @checkable ||= cases_allowing("check_guesses")

  def cases_allowing(use) = RepairCases.allowing(use).order(:first_sent_at, :id).map { RepairCase.new(it) }

  def waiting = scorable_by_car.select { it.waiting? && it.last_sent_at >= OPEN_FOR.ago }

  def score(verdicts)
    right = verdicts.count(:right)
    { right:, decided: right + verdicts.count(:wrong) }
  end

  def left_out
    grades = scorable_by_code.reject(&:waiting?).map(&:earned_grade)
    DiagnosisOutcome::LEFT_OUT_GRADES.to_h { [ it, grades.count(it) ] }
  end

  def scores_by(cases)
    named = cases.flat_map { |repair_case| yield(repair_case).map { |name| [ name, repair_case.first_guess_verdict ] } }
    scores = named.group_by(&:first).map { |name, pairs| { name:, **score(pairs.map(&:last)) } }
    scores.select { it[:decided].positive? }.sort_by { [ -it[:decided], it[:name] ] }
  end

  def by_version
    scores = scores_by(checkable.select(&:guess_version)) { [ it.guess_version ] }
    scores.sort_by { version_numbers(it[:name]) }.reverse
  end

  def version_numbers(version) = version.scan(/\d+/).map(&:to_i)

  def problems(repair_case)
    families = repair_case.codes.map { it.first(FAMILY_CHARS) }.uniq
    families.presence || [ repair_case.symptom || UNKNOWN_PROBLEM ]
  end
end
