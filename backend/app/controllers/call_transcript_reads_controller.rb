class CallTranscriptReadsController < ActionController::API
  include AdminRead

  LISTED = %i[id uploaded_at install_id call_id started_at length_ms app_version platform tools car turns_withheld log_withheld tool_answers_withheld rating rating_why].freeze
  PAGE = 200

  def index
    counted = CallTranscript.select(*LISTED, "jsonb_array_length(turns) AS turn_count", "jsonb_array_length(log) AS log_lines", "jsonb_array_length(tool_answers) AS tool_answer_count")
    rows = page(counted, :uploaded_at, PAGE)
    render json: { transcripts: rows.map { it.slice(*LISTED, :turn_count, :log_lines, :tool_answer_count) }, next: next_page(rows, :uploaded_at, PAGE) }
  end

  def show
    transcript = CallTranscript.find_by(id: Integer(params[:id], 10, exception: false))
    return head :not_found unless transcript
    opened(CallTranscript.table_name, rows: 1)
    render json: transcript.slice(*LISTED, :turns, :log, :tool_answers)
  end
end
