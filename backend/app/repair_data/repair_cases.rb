module RepairCases
  BEST_COPY_FIRST = [ :outcome_id, DiagnosisOutcome.arel_table[:result].in(DiagnosisOutcome::WAITING).asc, { uploaded_at: :desc, id: :desc } ].freeze

  module_function

  def allowing(use)
    periods = SharingTerms.periods(use)
    one_copy_each(of_phones.where(created_at: periods, uploaded_at: periods))
  end

  def without_permission(use) = kept.count - allowing(use).count

  def kept = one_copy_each(of_phones)

  def of_phones = DiagnosisOutcome.where(install_id: Install.phone.select(:id))

  def one_copy_each(copies)
    DiagnosisOutcome.where(id: copies.select("DISTINCT ON (outcome_id) diagnosis_outcomes.id").order(*BEST_COPY_FIRST))
  end
end
