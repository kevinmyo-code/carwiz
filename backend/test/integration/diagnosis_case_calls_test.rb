require "test_helper"

class DiagnosisCaseCallsTest < ActionDispatch::IntegrationTest
  include CapturedLog

  CALL = "1766145600000".freeze
  LATER_CALL = "1766149200000".freeze
  OUTCOME_ID = "7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35".freeze
  KASE = {
    car: { year: 2006, make: "BMW", model: "330i", engine_liters: 3.0, fuel: "Gasoline" }, codes: [ "P0301" ], symptom: nil, ranked: [ "ignition_coil", "spark_plugs" ],
    result: "open", fixed: nil, proof: nil, days_to_result: nil, app_version: "0.9.1", platform: "android"
  }.freeze

  setup do
    travel_to Time.utc(2026, 12, 25, 12)
    @token = register
  end

  def send_text(call_id = CALL, token: @token)
    post "/call_transcripts", headers: bearer(token), as: :json, params: {
      call_id:, started_at: "2026-12-25T09:00:00Z", length_ms: 95_000, app_version: "0.9.0", platform: "android", tools: [],
      turns: [ { who: "user", at_ms: 1_200, text: "What does P0301 mean?", photo: false } ]
    }
    CallTranscript.find_by!(install: Install.authenticate(token), call_id:).id
  end

  def upload(token: @token, **fields)
    put "/diagnosis_outcomes/#{OUTCOME_ID}", params: KASE.merge(fields), headers: bearer(token), as: :json
  end

  def link = DiagnosisOutcome.sole.call_transcript_id

  test "a case keeps the version that guessed and points to the text of its call, without the call's id" do
    text = send_text

    upload(call_id: CALL, guess_version: "0.9.0")

    assert_response :created
    assert_equal [ text, "0.9.0", "0.9.1" ], DiagnosisOutcome.pick(:call_transcript_id, :guess_version, :app_version)
    refute_includes DiagnosisOutcome.sole.attributes.to_json, CALL
  end

  test "a call whose text this install did not send gives no link" do
    send_text(token: register)

    upload(call_id: CALL)

    assert_response :created
    assert_nil link
  end

  test "each replacement says anew which call and which version, and one that says neither clears both" do
    send_text
    later = send_text(LATER_CALL)
    upload(call_id: CALL, guess_version: "0.9.0")

    upload(call_id: LATER_CALL, guess_version: "0.9.1")
    assert_response :ok
    assert_equal [ later, "0.9.1" ], DiagnosisOutcome.pick(:call_transcript_id, :guess_version)

    upload
    assert_response :ok
    assert_equal [ nil, nil ], DiagnosisOutcome.pick(:call_transcript_id, :guess_version)
  end

  test "the case stays and its link goes when the text goes, however it goes" do
    {
      "one call deleted" => -> { delete "/call_transcripts/#{CALL}", headers: bearer(@token) },
      "every call deleted" => -> { delete "/call_transcripts", headers: bearer(@token) },
      "the text a year old" => -> { DailyExpiry.delete_expired("transcript_expiry") }
    }.each do |how, deletes|
      text = send_text
      upload(call_id: CALL)
      assert_equal text, link, how
      CallTranscript.update_all(started_at: 366.days.ago)

      deletes.call

      assert_equal [ 0, nil ], [ CallTranscript.count, link ], how
    end
  end

  test "Delete my data deletes a case together with the text that it points to" do
    send_text
    upload(call_id: CALL)

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal [ 0, 0 ], [ CallTranscript.count, DiagnosisOutcome.count ]
  end

  test "a call id or a version that is not valid refuses the case" do
    [ nil, "", "a" * 101, "a\0", 1_766_145_600_000 ].map { { call_id: it } }.concat([ nil, "", "a" * 41, "a\0", 9 ].map { { guess_version: it } }).each do |fields|
      upload(**fields)

      assert_response :bad_request, fields.inspect
      assert_equal "#{fields.keys.first} is not valid", response.parsed_body["error"]
    end
    assert_equal 0, DiagnosisOutcome.count
  end

  test "the route of older app versions refuses both" do
    judged = KASE.except(:symptom, :proof).merge(outcome_id: OUTCOME_ID, result: "confirmed", fixed: "ignition_coil", days_to_result: 15)
    [ { call_id: CALL }, { guess_version: "0.9.0" } ].each do |fields|
      post "/diagnosis_outcomes", params: judged.merge(fields), headers: bearer(@token), as: :json

      assert_response :bad_request, fields.inspect
    end
  end

  test "the request log holds no id of the call" do
    log = capture_log { upload(call_id: CALL, guess_version: "0.9.0") }

    assert_response :created
    refute_includes log, CALL
  end
end
