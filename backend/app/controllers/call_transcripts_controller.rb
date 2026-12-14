class CallTranscriptsController < ApplicationController
  wrap_parameters false

  rescue_from CallTranscriptForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  STATUS = { stored: :created, repeated: :ok, refused: :too_many_requests }.freeze

  def create
    count = install.keep_transcript(CallTranscriptForm.parse(request.request_parameters), day: Date.current)
    Rails.logger.info("call_transcript #{count.outcome}")
    return head(STATUS.fetch(count.outcome)) unless count.outcome == :refused
    render json: { transcripts_today: count.used, daily_transcript_limit: count.limit }, status: STATUS.fetch(count.outcome)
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
