require "test_helper"

class FeedbackExpiryTest < ActiveSupport::TestCase
  include CapturedLog

  setup { @install = Install.register.first }

  def feedback_from(age)
    @install.feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_said: "Show fuel economy.",
      app_version: "0.4.1", platform: "android", created_at: age.ago)
  end

  test "feedback older than 180 days is deleted and younger feedback is kept" do
    kept = feedback_from(179.days)
    feedback_from(181.days)

    FeedbackExpiry.delete_expired

    assert_equal [ kept.id ], Feedback.pluck(:id)
  end

  test "each run logs how many it deleted" do
    feedback_from(200.days)

    log = capture_log { FeedbackExpiry.delete_expired }

    assert_match(/feedback_expiry deleted=1/, log)
  end

  test "a run that fails logs the failure and the next run still deletes" do
    feedback_from(200.days)
    failing = Feedback.method(:expired)
    Feedback.define_singleton_method(:expired) { |*| raise ActiveRecord::ConnectionNotEstablished }

    log = capture_log { FeedbackExpiry.run_once }

    assert_match(/feedback_expiry failed error=ActiveRecord::ConnectionNotEstablished/, log)
    Feedback.define_singleton_method(:expired, failing)
    FeedbackExpiry.run_once
    assert_equal 0, Feedback.count
  ensure
    Feedback.define_singleton_method(:expired, failing)
  end

  test "start keeps deleting on its schedule after a run raises an error that is not a StandardError" do
    feedback_from(200.days)
    failing = Feedback.method(:expired)
    calls = 0
    Feedback.define_singleton_method(:expired) do |*args|
      calls += 1
      raise NotImplementedError if calls == 1
      failing.call(*args)
    end

    log = capture_log do
      loop_thread = FeedbackExpiry.start(every: 0.01)
      deadline = 5.seconds.from_now
      sleep 0.01 while Feedback.count.positive? && Time.current < deadline
      loop_thread.kill.join
    end

    assert_equal 0, Feedback.count
    assert_match(/feedback_expiry failed error=NotImplementedError/, log)
  ensure
    Feedback.define_singleton_method(:expired, failing)
  end
end
