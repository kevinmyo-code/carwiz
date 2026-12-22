class CallRatingsController < ApplicationController
  rescue_from CallTranscriptForm::Invalid, CallRatingForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def update
    raise CallTranscriptForm::Invalid, "call_id is not valid" unless CallTranscriptForm.call_id?(params[:call_id])
    rated = install.rate_call(params[:call_id], CallRatingForm.parse(request_body))
    Rails.logger.info("call_rating #{rated ? "stored" : "no_transcript"}")
    head rated ? :no_content : :gone
  end
end
