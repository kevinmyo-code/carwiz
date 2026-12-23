class FeedbacksController < ApplicationController
  rescue_from FeedbackForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    fields = FeedbackForm.parse(request_body)
    count = install.keep_feedback(fields, day: Date.current)
    return refuse(count) unless count.outcome == :stored
    Rails.logger.info("feedback sent type=#{fields["kind"]}")
    FeedbackFiling.file(count.feedback)
    head :created
  end

  private

  def refuse(count)
    Rails.logger.info("feedback #{count.outcome}")
    case count.outcome
    when :refused then render json: { feedback_today: count.used, daily_feedback_limit: count.limit }, status: :too_many_requests
    when :all_installs_refused then render json: { why: "all_installs_limit", all_installs_daily_feedback_limit: Feedback::ALL_INSTALLS_DAILY_LIMIT, all_installs_daily_feedback_bytes: Feedback::ALL_INSTALLS_DAILY_BYTES }, status: :too_many_requests
    end
  end
end
