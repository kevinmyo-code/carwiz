class InstallsController < ApplicationController
  include AddressRateLimit

  SIGN_UPS_PER_HOUR = 10
  DECLARED_DEVICES = %w[phone test_lab].freeze

  skip_before_action :authenticate_install, only: :create
  rate_limit_by_address to: SIGN_UPS_PER_HOUR, within: 1.hour, only: :create

  def create
    device = request_body.fetch("device", "phone")
    return render json: { error: "device must be one of #{DECLARED_DEVICES.join(", ")}" }, status: :bad_request unless DECLARED_DEVICES.include?(device)

    registered, token = Install.register(device:)
    render json: { install_id: registered.id, token: }, status: :created
  end

  def show
    render json: { install_id: install.id }
  end

  def destroy
    install.forget!
    head :no_content
  end
end
