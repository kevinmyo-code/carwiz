class AdminOpenCasesController < ActionController::API
  include AdminRead

  def index
    open_cases = BusinessMetrics.new.scoreboard.open_cases
    opened(DiagnosisOutcome.table_name, rows: open_cases.size)
    response.set_header("Cache-Control", "no-store")
    render json: { open_cases: }
  end
end
