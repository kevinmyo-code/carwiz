class AppVersionsController < ApplicationController
  skip_before_action :authenticate_install

  def show
    render json: Rails.configuration.x.app_versions.fetch(params[:platform]).to_h
  end
end
