class CallTranscriptReadsController < ActionController::API
  include AdminRead

  LISTED = %i[id uploaded_at install_id call_id started_at length_ms app_version platform tools car turns_withheld log_withheld tool_answers_withheld rating rating_why].freeze
  PAGE = 200

  def index
    counted = CallTranscript.select(*LISTED, *CallTranscript::STORED_COUNTS)
    rows = page(counted, :uploaded_at, PAGE)
    render json: { transcripts: rows.map { it.slice(*LISTED, *CallTranscript::COUNTED.keys) }, next: next_page(rows, :uploaded_at, PAGE) }
  end

  def show
    transcript = CallTranscript.find_by(id: Integer(params[:id], 10, exception: false))
    return head :not_found unless transcript
    opened(CallTranscript.table_name, rows: 1)
    render json: transcript.slice(*LISTED, :turns, :log, :tool_answers)
  end
end
