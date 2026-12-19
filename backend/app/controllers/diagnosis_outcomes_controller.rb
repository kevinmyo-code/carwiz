class DiagnosisOutcomesController < ApplicationController
  wrap_parameters false

  rescue_from DiagnosisOutcomeForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    count = install.keep_outcome(DiagnosisOutcomeForm.parse(request.request_parameters), day: Date.current)
    Rails.logger.info("diagnosis_outcome #{count.outcome}")
    return head(CallTranscriptsController::STATUS.fetch(count.outcome)) unless count.outcome == :refused
    render json: { outcomes_today: count.used, daily_outcome_limit: count.limit }, status: :too_many_requests
  end
end
