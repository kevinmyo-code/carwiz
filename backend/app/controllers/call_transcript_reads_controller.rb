class CallTranscriptReadsController < ActionController::API
  include AdminRead

  LISTED = %i[id uploaded_at install_id call_id started_at length_ms app_version platform tools turns_withheld log_withheld].freeze
  PAGE = 200

  def index
    counted = CallTranscript.select(*LISTED, "jsonb_array_length(turns) AS turn_count", "jsonb_array_length(log) AS log_lines")
    rows = page(counted, :uploaded_at, PAGE)
    render json: { transcripts: rows.map { it.slice(*LISTED, :turn_count, :log_lines) }, next: next_page(rows, :uploaded_at, PAGE) }
  end

  def show
    transcript = CallTranscript.find_by(id: Integer(params[:id], 10, exception: false))
    return head :not_found unless transcript
    render json: transcript.slice(*LISTED, :turns, :log)
  end
end
