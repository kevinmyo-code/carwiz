class CallTranscriptsController < ApplicationController
  rescue_from CallTranscriptForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  STATUS = { stored: :created, repeated: :ok, refused: :too_many_requests, all_installs_refused: :too_many_requests }.freeze

  def create
    count = install.keep_transcript(CallTranscriptForm.parse(request_body), day: Date.current)
    Rails.logger.info("call_transcript #{count.outcome}")
    status = STATUS.fetch(count.outcome)
    case count.outcome
    when :refused then render json: { transcripts_today: count.used, daily_transcript_limit: count.limit }, status:
    when :all_installs_refused then render json: { why: "all_installs_limit", all_installs_daily_transcript_limit: CallTranscript::ALL_INSTALLS_DAILY_LIMIT, all_installs_daily_transcript_bytes: CallTranscript::ALL_INSTALLS_DAILY_BYTES }, status:
    else head status
    end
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
