class InstallsController < ApplicationController
  skip_before_action :authenticate_install, only: :create

  def create
    registered, token = Install.register
    render json: { install_id: registered.id, token: }, status: :created
  end

  def show
    render json: {
      install_id: install.id,
      turns_today: install.turns_on(Date.current),
      daily_turn_limit: Rails.configuration.x.daily_turn_limit
    }
  end

  def destroy
    install.forget!
    LiveSlots::SHARED.reclaim_all(install.id)
    head :no_content
  end
end
