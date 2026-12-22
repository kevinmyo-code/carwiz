class ProfilesController < ApplicationController
  include SignedIn

  def show
    render json: user.profile
  end

  def update
    user.rename(ProfileName.parse(request_body["name"]))
    render json: user.profile
  rescue ProfileName::Invalid => e
    render json: { error: e.message }, status: :bad_request
  end
end
