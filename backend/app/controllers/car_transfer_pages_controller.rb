class CarTransferPagesController < ActionController::API
  PAGE = Rails.root.join("app/transfers/car.html").read.freeze

  def show
    response.headers["Referrer-Policy"] = "no-referrer"
    response.headers["Cache-Control"] = "no-store"
    render html: PAGE.html_safe
  end
end
