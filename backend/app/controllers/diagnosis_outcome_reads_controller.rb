class DiagnosisOutcomeReadsController < ActionController::API
  include AdminRead

  LISTED = %i[id uploaded_at created_at outcome_id car codes symptom ranked fixed result proof days_to_result grade evidence app_version platform].freeze
  PAGE = 200

  def index
    rows = page(DiagnosisOutcome.select(*LISTED), :uploaded_at, PAGE)
    render json: { outcomes: rows.map { it.slice(*LISTED) }, next: next_page(rows, :uploaded_at, PAGE) }
  end
end
