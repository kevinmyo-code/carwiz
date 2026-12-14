class CallTranscriptsController < ApplicationController
  wrap_parameters false

  rescue_from CallTranscriptForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    stored = install.keep_transcript(CallTranscriptForm.parse(request.request_parameters))
    Rails.logger.info("call_transcript #{stored ? "stored" : "repeated"}")
    head(stored ? :created : :ok)
  end

  def destroy_all
    deleted = install.call_transcripts.delete_all
    Rails.logger.info("call_transcripts deleted=#{deleted}")
    head :no_content
  end

  def destroy
    raise CallTranscriptForm::Invalid, "call_id is not valid" unless CallTranscriptForm.call_id?(params[:call_id])
    deleted = install.call_transcripts.where(call_id: params[:call_id]).delete_all
    Rails.logger.info("call_transcripts deleted=#{deleted}")
    head :no_content
  end
end
