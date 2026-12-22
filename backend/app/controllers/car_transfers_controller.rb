class CarTransfersController < ApplicationController
  include InstallRateLimit
  include CarTransferAnswers

  rate_limit_by_install_and_address error: "too_many_transfers"

  def create
    transfer = CarTransfer.offer(install, request_body)
    render json: { code: transfer.code, expires_at: transfer.expires_at.iso8601 }, status: :created
  end

  def show = render(json: own_transfer.for_seller)

  def destroy
    own_transfer.cancel
    head :no_content
  end

  private

  def own_transfer = install.car_transfers.live.find_by(code: params[:code]) || raise(CarTransfer::Missing)
end
