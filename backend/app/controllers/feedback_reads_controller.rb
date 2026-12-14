class FeedbackReadsController < ActionController::API
  include AdminRead

  FIELDS = %i[id created_at install_id kind summary user_said turn_marks app_version platform].freeze
  PAGE = 500

  def index
    rows = page(Feedback, :created_at, PAGE)
    render json: { feedback: rows.map { it.slice(*FIELDS) }, next: next_page(rows, :created_at, PAGE) }
  end
end
