class DiagnosticLogReadsController < ActionController::API
  include AdminRead

  LISTED = %i[id uploaded_at install_id batch_id app_version platform first_at last_at dropped lines_withheld crashed].freeze
  PAGE = 200

  def index
    listed = DiagnosticLog.joins(:install).select(*LISTED.map { "diagnostic_logs.#{it}" }, "installs.device", "jsonb_array_length(lines) AS line_count")
    listed = listed.where(install_id: params[:install_id]) if params[:install_id]
    listed = listed.where(crashed: true) if params[:crashed] == "true"
    rows = page(listed, :uploaded_at, PAGE)
    render json: { diagnostic_logs: rows.map { it.slice(*LISTED, :line_count, :device) }, next: next_page(rows, :uploaded_at, PAGE) }
  end

  def show
    log = DiagnosticLog.find_by(id: Integer(params[:id], 10, exception: false))
    return head :not_found unless log
    opened(DiagnosticLog.table_name, rows: 1)
    render json: log.slice(*LISTED, :lines).merge(device: log.install.device)
  end
end
