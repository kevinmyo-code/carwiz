class AdminWrongGuessesController < ActionController::API
  include AdminRead

  def index
    wrong_guesses = BusinessMetrics.new.scoreboard.wrong_guesses
    opened(DiagnosisOutcome.table_name, rows: wrong_guesses.size)
    response.set_header("Cache-Control", "no-store")
    render json: { wrong_guesses:, listed_at_most: DiagnosisScoreboard::WRONG_GUESSES_LISTED }
  end
end
