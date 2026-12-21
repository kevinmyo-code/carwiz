class DiagnosisOutcomesController < ApplicationController
  wrap_parameters false

  rescue_from DiagnosisOutcomeForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  STATUS = CallTranscriptsController::STATUS.merge(replaced: :ok).freeze

  def create
    answer install.keep_outcome(DiagnosisOutcomeForm.parse(request.request_parameters), day: Date.current)
  end

  def replace
    answer install.keep_latest_outcome(DiagnosisOutcomeForm.parse_case(params[:outcome_id], request.request_parameters), day: Date.current)
  end

  private

  def answer(count)
    Rails.logger.info("diagnosis_outcome #{count.outcome}")
    return head(STATUS.fetch(count.outcome)) unless count.outcome == :refused
    render json: { outcomes_today: count.used, daily_outcome_limit: count.limit }, status: :too_many_requests
  end
end
