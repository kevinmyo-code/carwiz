module SignedIn
  extend ActiveSupport::Concern

  included do
    before_action :require_user
    rescue_from(User::NotSignedIn) { refuse_not_signed_in }
  end

  private

  def user = install.user

  def require_user
    refuse_not_signed_in unless user
  end

  def refuse_not_signed_in = render(json: { error: "not_signed_in" }, status: :forbidden)
end
