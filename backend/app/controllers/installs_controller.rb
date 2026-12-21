class InstallsController < ApplicationController
  SIGN_UPS_PER_HOUR = 10
  SIGN_UPS = ActiveSupport::Cache::MemoryStore.new

  skip_before_action :authenticate_install, only: :create
  rate_limit to: SIGN_UPS_PER_HOUR, within: 1.hour, only: :create, store: SIGN_UPS

  def create
    registered, token = Install.register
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
