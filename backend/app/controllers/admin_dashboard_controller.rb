class AdminDashboardController < ActionController::API
  PAGE = Rails.root.join("app/dashboard/admin.html").read.freeze

  def show
    render html: PAGE.html_safe
  end
end
