require "test_helper"

class FeedbackExpiryTest < ActiveSupport::TestCase
  include CapturedLog

  setup { @install = Install.register.first }

  def feedback_from(age)
    @install.feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_words: [ "Show fuel economy." ],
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
end
