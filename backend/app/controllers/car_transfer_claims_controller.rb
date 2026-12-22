class CarTransferClaimsController < ApplicationController
  include AddressRateLimit
  include CarTransferAnswers

  CLAIMS_PER_HOUR = 120

  rate_limit_by_address to: CLAIMS_PER_HOUR, within: 1.hour, with: -> { render json: { error: "too_many_transfers" }, status: :too_many_requests }

  def open = render(json: transfer.open_for(install))

  def take
    transfer.take(install)
    head :no_content
  end

  def received
    transfer.receive(install)
    head :no_content
  end

  private

  def transfer = CarTransfer.claimed(params[:code], request_body["claim"])
end
