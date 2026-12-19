class AdminBillsController < ActionController::API
  include AdminRead

  def show
    render json: VendorBills.read
  end
end
