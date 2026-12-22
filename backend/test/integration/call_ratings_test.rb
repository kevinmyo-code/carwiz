require "test_helper"

class CallRatingsTest < ActionDispatch::IntegrationTest
  include DeletionRace

  CALL = "1766404800000"
  BAD_WHYS = %w[not_asked not_said misheard wrong_diagnosis too_slow something_else].freeze

  setup do
    travel_to Time.utc(2026, 12, 22, 12)
    @token = register
    transcribed(@token)
  end

  def transcribed(token, call_id = CALL)
    Install.authenticate(token).call_transcripts.create!(call_id:, turns: [], turns_withheld: 0, tools: [], started_at: Time.current, length_ms: 1_000,
      app_version: "0.9.0", platform: "android", uploaded_at: Time.current)
  end

  def rate(body = { verdict: "good", why: nil }, call_id: CALL, token: @token)
    put "/call_transcripts/#{call_id}/rating", params: body, headers: bearer(token), as: :json
  end

  def kept(token = @token) = Install.authenticate(token).call_transcripts.pick(:rating, :rating_why)

  test "a good call and each reason for a bad one are kept with the transcript, and the latest wins" do
    [ [ "good", nil ], *BAD_WHYS.map { [ "bad", it ] }, [ "good", nil ] ].each do |verdict, why|
      2.times do
        rate({ verdict:, why: })

        assert_response :no_content
        assert_equal [ verdict, why ], kept
      end
    end
  end

  test "a transcript that was never rated has no rating" do
    assert_equal [ nil, nil ], kept
  end

  test "a call with no transcript of this install answers gone" do
    other = register
    transcribed(other, "another-call")

    rate(token: other)
    assert_response :gone
    delete "/call_transcripts/#{CALL}", headers: bearer(@token)
    rate
    assert_response :gone

    assert_equal [ [ nil, nil ] ], CallTranscript.pluck(:rating, :rating_why)
  end

  test "a rating of a call id that two installs share changes only the sender's" do
    other = register
    transcribed(other)

    rate({ verdict: "bad", why: "misheard" })

    assert_equal [ [ "bad", "misheard" ], [ nil, nil ] ], [ kept, kept(other) ]
  end

  test "a body that is not one rating is refused and changes nothing" do
    rate({ verdict: "bad", why: "too_slow" })
    [
      {}, { verdict: "good" }, { why: nil }, { verdict: nil, why: nil }, { verdict: "great", why: nil }, { verdict: [ "good" ], why: nil },
      { verdict: "good", why: "misheard" }, { verdict: "bad", why: nil }, { verdict: "bad", why: "it was rude" }, { verdict: "bad", why: [ "misheard" ] },
      { verdict: "good", why: nil, words: "thanks" }
    ].each do |body|
      rate(body)

      assert_response :bad_request, body.inspect
    end
    rate(call_id: "x" * (TurnId::LIMIT + 1))
    assert_response :bad_request
    assert_equal [ "bad", "too_slow" ], kept
  end

  test "rating needs a valid token" do
    rate(token: "not-a-real-token")

    assert_response :unauthorized
    assert_equal [ nil, nil ], kept
  end

  test "a rating whose install is deleted before it writes gets unauthorized" do
    deleted_after_authentication { rate }

    assert_response :unauthorized
  end
end
