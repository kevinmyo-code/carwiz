class FeedbacksController < ApplicationController
  wrap_parameters false

  rescue_from FeedbackForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    fields = FeedbackForm.parse(request.request_parameters)
    install.keep_feedback(fields)
    Rails.logger.info("feedback sent type=#{fields["kind"]}")
    head :created
  end
end
