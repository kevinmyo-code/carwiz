require "test_helper"

class DailyExpiryTest < ActiveSupport::TestCase
  include CapturedLog

  setup { @install = Install.register.first }

  def feedback_from(age)
    @install.feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_said: "Show fuel economy.",
      app_version: "0.4.1", platform: "android", created_at: age.ago)
  end

  def transcript_from(uploaded:, started: uploaded)
    @install.call_transcripts.create!(call_id: SecureRandom.uuid, turns: [], turns_withheld: 0, tools: [], started_at: started.ago,
      length_ms: 1_000, app_version: "0.4.1", platform: "android", uploaded_at: uploaded.ago)
  end

  def outcome_from(age)
    @install.diagnosis_outcomes.create!(outcome_id: SecureRandom.uuid, car: {}, codes: [ "P0171" ], ranked: [ "vacuum_leak" ], fixed: "vacuum_leak",
      result: "confirmed", days_to_result: 14, app_version: "0.5.0", platform: "android", uploaded_at: age.ago)
  end

  def diagnostic_log_from(age)
    @install.diagnostic_logs.create!(batch_id: SecureRandom.uuid, app_version: "0.6.0", platform: "android", dropped: 0, lines: [], lines_withheld: 0,
      first_at: age.ago, last_at: age.ago, uploaded_at: age.ago)
  end

  def with_expired_failing(model, error)
    failing = model.method(:expired)
    calls = 0
    model.define_singleton_method(:expired) do |*args|
      calls += 1
      raise error if calls == 1
      failing.call(*args)
    end
    yield
  ensure
    model.define_singleton_method(:expired, failing)
  end

  test "feedback older than 180 days is deleted and younger feedback is kept" do
    kept = feedback_from(179.days)
    feedback_from(181.days)

    DailyExpiry.delete_expired("feedback_expiry")

    assert_equal [ kept.id ], Feedback.pluck(:id)
  end

  test "a transcript uploaded or started over a year ago is deleted and a younger one is kept" do
    kept = transcript_from(uploaded: 364.days)
    transcript_from(uploaded: 366.days)
    transcript_from(uploaded: 1.day, started: 366.days)

    DailyExpiry.delete_expired("transcript_expiry")

    assert_equal [ kept.id ], CallTranscript.pluck(:id)
  end

  test "an outcome uploaded over a year ago is deleted and a younger one is kept" do
    kept = outcome_from(364.days)
    outcome_from(366.days)

    DailyExpiry.delete_expired("outcome_expiry")

    assert_equal [ kept.id ], DiagnosisOutcome.pluck(:id)
  end

  test "a diagnostic log batch uploaded over 90 days ago is deleted and a younger one is kept" do
    kept = diagnostic_log_from(89.days)
    diagnostic_log_from(91.days)

    DailyExpiry.delete_expired("diagnostic_log_expiry")

    assert_equal [ kept.id ], DiagnosticLog.pluck(:id)
  end

  test "turn counts, talk seconds, and deeper looks from over a year ago are deleted and younger ones are kept" do
    kept_turn = @install.usage_turns.create!(turn_id: "turn-364", day: 364.days.ago.to_date)
    @install.usage_turns.create!(turn_id: "turn-366", day: 366.days.ago.to_date)
    kept_talk = @install.voice_talks.create!(call_id: "call-364", day: 364.days.ago.to_date, seconds: 60)
    @install.voice_talks.create!(call_id: "call-366", day: 366.days.ago.to_date, seconds: 60)
    kept_consult = @install.consults.create!(why: "asked", day: 364.days.ago.to_date)
    @install.consults.create!(why: "asked", day: 366.days.ago.to_date)

    %w[turn_expiry talk_expiry consult_expiry].each { DailyExpiry.delete_expired(it) }

    assert_equal [ [ kept_turn.id ], [ kept_talk.id ], [ kept_consult.id ] ], [ UsageTurn.pluck(:id), VoiceTalk.pluck(:id), Consult.pluck(:id) ]
  end

  test "the counts that all installs share are deleted after a year and younger ones are kept" do
    { "voice_key_day_expiry" => VoiceKeyDay, "consult_day_expiry" => ConsultDay, "car_build_day_expiry" => CarBuildDay }.each do |name, days|
      [ 364, 366 ].each { days.take(it.days.ago.to_date) }

      DailyExpiry.delete_expired(name)

      assert_equal [ 364.days.ago.to_date ], days.pluck(:day), name
    end
  end

  test "a record of who opened the data is deleted after a year and a younger one is kept" do
    [ 364, 366 ].each { DataRead.record("feedbacks", rows: it, at: it.days.ago) }

    DailyExpiry.delete_expired("data_read_expiry")

    assert_equal [ 364 ], DataRead.pluck(:rows)
  end

  test "a consult's answer and findings are cleared after 7 days, though the install never consults again" do
    old, failed, recent = [ [ 8.days, "The coil." ], [ 8.days, nil ], [ 6.days, "The coil." ] ].map do |age, answer|
      @install.consults.create!(why: "user_asked", day: age.ago.to_date, answer:, sources: answer && [], failed: answer.nil?, findings_hmac: "a" * 64, created_at: age.ago)
    end

    log = capture_log { DailyExpiry.run_once }

    [ old, failed ].each { assert_equal [ nil, nil, nil, "user_asked" ], it.reload.values_at(:answer, :sources, :findings_hmac, :why) }
    assert_equal [ "The coil.", "a" * 64 ], recent.reload.values_at(:answer, :findings_hmac)
    assert_match(/consult_answer_expiry cleared=2/, log)
  end

  test "each run deletes every kind and logs how many of each it deleted" do
    feedback_from(200.days)
    transcript_from(uploaded: 400.days)
    transcript_from(uploaded: 400.days)
    outcome_from(400.days)
    diagnostic_log_from(100.days)

    log = capture_log { DailyExpiry.run_once }

    assert_match(/feedback_expiry deleted=1/, log)
    assert_match(/transcript_expiry deleted=2/, log)
    assert_match(/outcome_expiry deleted=1/, log)
    assert_match(/diagnostic_log_expiry deleted=1/, log)
    assert_equal [ 0, 0, 0, 0 ], [ Feedback.count, CallTranscript.count, DiagnosisOutcome.count, DiagnosticLog.count ]
  end

  test "a failed kind logs its failure, the other kind still runs, and the next run deletes it" do
    feedback_from(200.days)
    transcript_from(uploaded: 400.days)

    with_expired_failing(Feedback, ActiveRecord::ConnectionNotEstablished) do
      log = capture_log { DailyExpiry.run_once }

      assert_match(/feedback_expiry failed error=ActiveRecord::ConnectionNotEstablished/, log)
      assert_equal [ 1, 0 ], [ Feedback.count, CallTranscript.count ]
      DailyExpiry.run_once
      assert_equal 0, Feedback.count
    end
  end

  test "start keeps deleting on its schedule after a run raises an error that is not a StandardError" do
    transcript_from(uploaded: 400.days)

    with_expired_failing(CallTranscript, NotImplementedError) do
      log = capture_log do
        loop_thread = DailyExpiry.start(every: 0.01)
        deadline = 5.seconds.from_now
        sleep 0.01 while CallTranscript.count.positive? && Time.current < deadline
        loop_thread.kill.join
      end

      assert_equal 0, CallTranscript.count
      assert_match(/transcript_expiry failed error=NotImplementedError/, log)
    end
  end
end
