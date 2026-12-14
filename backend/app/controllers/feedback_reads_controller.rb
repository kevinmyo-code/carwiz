class FeedbackReadsController < ActionController::API
  FIELDS = %i[id created_at install_id kind summary user_said turn_marks app_version platform].freeze
  PAGE = 500

  before_action :admin_only

  def index
    rows = page(Time.iso8601(params.require(:since)), params[:after_id]&.then { Integer(it, 10) }).to_a
    render json: { feedback: rows.map { it.slice(*FIELDS) }, next: next_page(rows) }
  rescue ArgumentError, TypeError, ActionController::ParameterMissing
    render json: { error: "since must be an ISO 8601 time, and after_id a whole number" }, status: :bad_request
  end

  private

  def page(since, after_id)
    after = after_id ? Feedback.where("(created_at, id) > (?, ?)", since, after_id) : Feedback.where(created_at: since..)
    after.order(:created_at, :id).limit(PAGE)
  end

  def next_page(rows)
    return nil if rows.size < PAGE
    { since: rows.last.created_at.utc.iso8601(6), after_id: rows.last.id }
  end

  def admin_only
    key = Rails.configuration.x.feedback_read_key
    given = request.headers["X-Otto-Admin-Key"]
    head :not_found unless key.present? && given.present? && ActiveSupport::SecurityUtils.secure_compare(given, key)
  end
end
