module FeedbackExpiry
  EVERY = 1.day

  module_function

  def start(every: EVERY)
    Thread.new do
      loop do
        Rails.application.executor.wrap { run_once }
        sleep every
      end
    end
  end

  def run_once
    delete_expired
  rescue SignalException, SystemExit
    raise
  rescue Exception => error
    Rails.logger.error("feedback_expiry failed error=#{error.class}")
  end

  def delete_expired
    deleted = Feedback.expired.delete_all
    Rails.logger.info("feedback_expiry deleted=#{deleted}")
  end
end
