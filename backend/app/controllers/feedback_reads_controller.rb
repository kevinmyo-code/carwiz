class FeedbackReadsController < ActionController::API
  FIELDS = %i[id created_at install_id kind summary user_said turn_marks app_version platform].freeze

  before_action :admin_only

  def index
    since = Time.iso8601(params.require(:since))
    render json: { feedback: Feedback.where(created_at: since..).order(:created_at, :id).map { it.slice(*FIELDS) } }
  rescue ArgumentError, ActionController::ParameterMissing
    render json: { error: "since must be an ISO 8601 time" }, status: :bad_request
  end

  private

  def admin_only
    key = Rails.configuration.x.feedback_read_key
    given = request.headers["X-Otto-Admin-Key"]
    head :not_found unless key.present? && given.present? && ActiveSupport::SecurityUtils.secure_compare(given, key)
  end
end
