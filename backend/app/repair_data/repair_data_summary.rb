class RepairDataSummary
  READINGS_BOTH_TIMES = "jsonb_path_exists(evidence, '$.before.readings.*') AND jsonb_path_exists(evidence, '$.after.readings.*')".freeze

  def to_h
    {
      cases: kept.count,
      grades: DiagnosisOutcomeForm::GRADES.to_h { [ it, standings.fetch(it, 0) ] },
      waiting: standings.fetch("waiting", 0),
      readings_before_and_after: kept.where(READINGS_BOTH_TIMES).count,
      uses: SharingTerms::USES.map { |use, words| { use:, words:, cases: RepairCases.allowing(use).count } }
    }
  end

  private

  def kept = RepairCases.kept

  def standings = @standings ||= kept.select(:result, :grade, :proof).map { it.waiting? ? "waiting" : it.earned_grade }.tally
end
