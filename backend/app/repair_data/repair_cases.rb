module RepairCases
  ONE_ROW_FOR_EACH_CASE = <<~SQL.squish.freeze
    DISTINCT ON (outcome_id) diagnosis_outcomes.*,
    MIN(created_at) OVER (PARTITION BY outcome_id) AS first_sent_at,
    MAX(uploaded_at) OVER (PARTITION BY outcome_id) AS last_sent_at
  SQL
  BEST_COPY_FIRST = [ :outcome_id, DiagnosisOutcome.arel_table[:result].in(DiagnosisOutcome::WAITING).asc, { uploaded_at: :desc, id: :desc } ].freeze

  module_function

  def allowing(use)
    periods = SharingTerms.periods(use)
    kept.where(first_sent_at: periods, last_sent_at: periods)
  end

  def without_permission(use) = kept.count - allowing(use).count

  def kept
    copies = DiagnosisOutcome.where(install_id: Install.people.select(:id))
    DiagnosisOutcome.from(copies.select(ONE_ROW_FOR_EACH_CASE).order(*BEST_COPY_FIRST), :diagnosis_outcomes)
  end
end
