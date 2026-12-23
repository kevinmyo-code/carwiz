module AdminOnly
  extend ActiveSupport::Concern

  included { before_action :admin_only }

  private

  def admin_only
    key = Rails.configuration.x.feedback_read_key
    given = request.headers["X-Otto-Admin-Key"]
    head :not_found unless key.present? && given.present? && ActiveSupport::SecurityUtils.secure_compare(given, key)
  end
end
