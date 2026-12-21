class PushRegistrationsController < ApplicationController
  wrap_parameters false

  rescue_from(PushRegistrationForm::Invalid, CarFields::Invalid) { |error| render json: { error: error.message }, status: :bad_request }

  def update
    registration, cars = PushRegistrationForm.parse(request.request_parameters)
    install.register_push(registration, cars)
    head :no_content
  end

  def destroy
    install.forget_push
    head :no_content
  end
end
