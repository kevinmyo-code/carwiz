module DailyExpiry
  EVERY = 1.day

  EXPIRING = {
    "feedback_expiry" => -> { Feedback.expired },
    "transcript_expiry" => -> { CallTranscript.expired },
    "outcome_expiry" => -> { DiagnosisOutcome.expired },
    "diagnostic_log_expiry" => -> { DiagnosticLog.expired },
    "turn_expiry" => -> { UsageTurn.expired },
    "talk_expiry" => -> { VoiceTalk.expired },
    "voice_key_day_expiry" => -> { VoiceKeyDay.expired },
    "consult_day_expiry" => -> { ConsultDay.expired },
    "car_build_day_expiry" => -> { CarBuildDay.expired },
    "consult_expiry" => -> { Consult.expired },
    "tester_request_expiry" => -> { TesterRequest.expired },
    "car_transfer_expiry" => -> { CarTransfer.expired },
    "data_read_expiry" => -> { DataRead.expired }
  }.freeze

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
    EXPIRING.each_key { |name| run(name) { delete_expired(name) } }
    run("consult_answer_expiry") { Rails.logger.info("consult_answer_expiry cleared=#{Consult.clear_expired_answers}") }
    run("feedback_issues") { FeedbackFiling.file_unfiled }
    run("feedback_issue_deletes") { FeedbackIssueRemoval.remove_queued }
    run("apple_revocations") { AppleRevoker.revoke_queued }
    run("seal_plain_rows") { PlainRowSealing.seal_all }
  end

  def run(name)
    yield
  rescue SignalException, SystemExit
    raise
  rescue Exception => error
    Rails.logger.error("#{name} failed error=#{error.class}")
  end

  def delete_expired(name)
    deleted = EXPIRING.fetch(name).call.delete_all
    Rails.logger.info("#{name} deleted=#{deleted}")
  end
end
