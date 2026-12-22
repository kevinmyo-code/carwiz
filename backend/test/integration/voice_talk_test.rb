require "test_helper"

class VoiceTalkTest < ActionDispatch::IntegrationTest
  setup { @token = register }

  def report(call_id, seconds, token: @token)
    post "/voice_talk", params: { call_id:, seconds: }, headers: bearer(token), as: :json
  end

  test "a report answers today's talk, the daily minutes, and when they reset" do
    travel_to Time.utc(2026, 12, 18, 23, 59) do
      report("call-1", 90)
    end

    assert_response :ok
    assert_equal({ "talk_seconds_today" => 90, "daily_talk_minutes" => 30, "resets_at" => "2026-12-19T00:00:00Z" }, response.parsed_body)
  end

  test "a call's reports keep its longest talk, so a repeat or a late retry counts once" do
    report("call-1", 60)
    report("call-1", 120)
    report("call-1", 120)
    report("call-1", 60)

    assert_equal 120, response.parsed_body["talk_seconds_today"]
  end

  test "today's talk adds up every call of the install and no other install's" do
    report("call-1", 60)
    report("call-1", 300, token: register)
    report("call-2", 45)

    assert_equal 105, response.parsed_body["talk_seconds_today"]
  end

  test "a day books no more talk than its minutes and the last key's life, however much is reported" do
    3.times { report("call-#{it}", VoiceTalk::LONGEST_S) }

    assert_equal (30 + 10) * 60, response.parsed_body["talk_seconds_today"]
    assert_equal 1, VoiceTalk.count
  end

  test "a call that runs past midnight books its later talk to the new day" do
    travel_to(Time.utc(2026, 12, 18, 23, 55)) { report("call-1", 600) }

    travel_to(Time.utc(2026, 12, 19, 0, 5)) { report("call-1", 1_000) }

    assert_equal 400, response.parsed_body["talk_seconds_today"]
    assert_equal({ Date.new(2026, 12, 18) => 600, Date.new(2026, 12, 19) => 400 }, Install.authenticate(@token).voice_talks.group(:day).sum(:seconds))
  end

  test "talk from yesterday does not count today" do
    travel_to(1.day.ago) { report("call-1", 1_000) }

    report("call-2", 10)

    assert_equal 10, response.parsed_body["talk_seconds_today"]
  end

  test "a report without an install token is refused" do
    post "/voice_talk", params: { call_id: "call-1", seconds: 10 }, as: :json

    assert_response :unauthorized
  end

  test "a report with no call id or with seconds that are not a whole number in a day is a bad request" do
    [ { seconds: 10 }, { call_id: "", seconds: 10 }, { call_id: "call-1", seconds: -1 }, { call_id: "call-1", seconds: 86_401 }, { call_id: "call-1", seconds: "60" }, { call_id: "call-1", seconds: 1.5 } ].each do |body|
      post "/voice_talk", params: body, headers: bearer(@token), as: :json

      assert_response :bad_request, body.inspect
    end
  end

  test "deleting the install deletes its talk" do
    report("call-1", 60)

    delete "/install", headers: bearer(@token)

    assert_equal 0, VoiceTalk.count
  end
end
