class AdminBillsController < ActionController::API
  include AdminOnly

  def show
    render json: VendorBills.read
  end
end
