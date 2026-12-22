class DiagnosticLogsController < ApplicationController
  rescue_from DiagnosticLogForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    count = install.keep_diagnostic_log(DiagnosticLogForm.parse(request_body), day: Date.current)
    Rails.logger.info("diagnostic_log #{count.outcome}")
    status = CallTranscriptsController::STATUS.fetch(count.outcome)
    case count.outcome
    when :refused then render json: { diagnostic_logs_today: count.used, daily_diagnostic_log_limit: count.limit }, status:
    when :all_installs_refused then render json: { why: "all_installs_limit", all_installs_daily_diagnostic_log_limit: DiagnosticLog::ALL_INSTALLS_DAILY_LIMIT, all_installs_daily_diagnostic_log_bytes: DiagnosticLog::ALL_INSTALLS_DAILY_BYTES }, status:
    else head status
    end
  end

  def destroy_all
    deleted = install.diagnostic_logs.delete_all
    Rails.logger.info("diagnostic_logs deleted=#{deleted}")
    head :no_content
  end
end
