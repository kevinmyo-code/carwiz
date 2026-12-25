class FeedbacksController < ApplicationController
  rescue_from FeedbackForm::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    fields = FeedbackForm.parse(request_body).merge("report_id" => FeedbackForm.report_id(request.headers["Idempotency-Key"]))
    count = install.keep_feedback(fields, day: Date.current)
    case count.outcome
    when :stored then file(count.feedback)
    when :repeated then Rails.logger.info("feedback repeated type=#{fields["kind"]}")
    else return refuse(count)
    end
    head :created
  end

  private

  def file(feedback)
    Rails.logger.info("feedback sent type=#{feedback.kind}")
    FeedbackFiling.file(feedback)
  end

  def refuse(count)
    Rails.logger.info("feedback #{count.outcome}")
    case count.outcome
    when :refused then render json: { feedback_today: count.used, daily_feedback_limit: count.limit }, status: :too_many_requests
    when :all_installs_refused then render json: { why: "all_installs_limit", all_installs_daily_feedback_limit: Feedback::ALL_INSTALLS_DAILY_LIMIT, all_installs_daily_feedback_bytes: Feedback::ALL_INSTALLS_DAILY_BYTES }, status: :too_many_requests
    end
  end
end
