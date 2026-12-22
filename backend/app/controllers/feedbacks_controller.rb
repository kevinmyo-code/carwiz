class FeedbacksController < ApplicationController
  rescue_from FeedbackForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    fields = FeedbackForm.parse(request_body)
    count = install.keep_feedback(fields, day: Date.current)
    return render json: { feedback_today: count.used, daily_feedback_limit: count.limit }, status: :too_many_requests unless count.kept
    Rails.logger.info("feedback sent type=#{fields["kind"]}")
    FeedbackFiling.file(count.feedback)
    head :created
  end
end
