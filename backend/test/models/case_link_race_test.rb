require "test_helper"

class CaseLinkRaceTest < ActiveSupport::TestCase
  include LockRace

  self.use_transactional_tests = false

  CALL = "1766145600000".freeze
  KASE = {
    "outcome_id" => "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35", "car" => {}, "codes" => [ "P0301" ], "ranked" => [ "ignition_coil" ], "result" => "open",
    "app_version" => "0.9.1", "platform" => "android", "call_id" => CALL
  }.freeze

  setup do
    @install = Install.register.first
    @text = @install.call_transcripts.create!(call_id: CALL, turns: [], turns_withheld: 0, tools: [], started_at: Time.current, length_ms: 1, app_version: "0.9.0", platform: "android", uploaded_at: Time.current)
  end

  teardown { Install.delete_all }

  def send_case = Install.find(@install.id).keep_latest_outcome(KASE, day: Date.current).outcome

  def delete_text = CallTranscript.where(id: @text.id).delete_all

  test "a case that arrives while the text of its call is being deleted is kept without a link" do
    assert_equal :stored, while_uncommitted(-> { delete_text }, -> { send_case })

    assert_nil DiagnosisOutcome.sole.call_transcript_id
  end

  test "a text that is deleted while its case arrives leaves the case without a link" do
    assert_equal 1, while_uncommitted(-> { send_case }, -> { delete_text })

    assert_nil DiagnosisOutcome.sole.call_transcript_id
  end
end
