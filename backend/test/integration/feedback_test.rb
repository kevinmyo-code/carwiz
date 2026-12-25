require "test_helper"

class FeedbackTest < ActionDispatch::IntegrationTest
  include CapturedLog
  include DeletionRace
  include Incompressible

  MARKS = [ [ "turn_start state=listening via=vad", "end_of_turn reason=model after_last_word_ms=420" ], [ "stt_final ms=180 chars=40" ] ].freeze

  setup do
    @token = register
    @install = Install.authenticate(@token)
  end

  def suggestion(**fields)
    {
      type: "suggestion",
      summary: "Show fuel economy in the app.",
      user_said: "I have a suggestion: the app should show my fuel economy.",
      app_version: "0.4.1",
      platform: "android"
    }.merge(fields)
  end

  def problem(**fields) = suggestion(type: "problem", summary: "The app keeps disconnecting from the adapter.", turn_marks: MARKS, **fields)

  def send_feedback(body, token: @token, report_id: nil)
    post "/feedback", params: body, headers: bearer(token).merge({ "Idempotency-Key" => report_id }.compact), as: :json
  end

  def stored = Feedback.where(install_id: @install.id)

  test "a suggestion is stored with its summary, the user's turn, version, and platform, and no turn marks" do
    send_feedback(suggestion)

    assert_response :created
    row = stored.sole
    assert_equal [ "suggestion", "Show fuel economy in the app.", suggestion[:user_said], "0.4.1", "android", nil ],
      [ row.kind, row.summary, row.user_said, row.app_version, row.platform, row.turn_marks ]
  end

  test "a problem is stored with the turn marks it carries" do
    send_feedback(problem)

    assert_response :created
    row = stored.sole
    assert_equal [ "problem", MARKS ], [ row.kind, row.turn_marks ]
  end

  test "a report sent again with the same id is answered as sent, stored once, and counted once" do
    id = SecureRandom.uuid
    log = capture_log { 12.times { send_feedback(problem, report_id: id) } }

    assert_response :created
    assert_equal id, stored.sole.report_id
    assert_match(/feedback repeated type=problem/, log)
    send_feedback(problem, report_id: SecureRandom.uuid)
    assert_equal 2, stored.count
  end

  test "two installs may send the same report id" do
    id = SecureRandom.uuid
    send_feedback(suggestion, report_id: id)
    send_feedback(suggestion, report_id: id, token: register)

    assert_response :created
    assert_equal 2, Feedback.count
  end

  test "a report id that is not a UUID is refused and stores nothing" do
    send_feedback(suggestion, report_id: "report-1")

    assert_response :bad_request
    assert_equal 0, Feedback.count
  end

  test "a problem with no turn marks is stored with an empty list" do
    send_feedback(problem(turn_marks: []))

    assert_response :created
    assert_equal [], stored.sole.turn_marks
  end

  test "feedback with no token or an unknown token is unauthorized and stores nothing" do
    post "/feedback", params: suggestion, as: :json
    assert_response :unauthorized

    send_feedback(suggestion, token: "not-a-token")
    assert_response :unauthorized

    assert_equal 0, Feedback.count
  end

  test "feedback that is not valid is refused and stores nothing" do
    {
      "an unknown type" => suggestion(type: "praise"),
      "an empty summary" => suggestion(summary: " "),
      "a summary over 1,000 characters" => suggestion(summary: "a" * 1_001),
      "no user turn" => suggestion.except(:user_said),
      "a user turn over 2,000 characters" => suggestion(user_said: "a" * 2_001),
      "a user turn that is not text" => suggestion(user_said: [ "a" ]),
      "a VIN in the summary" => suggestion(summary: "My VIN is 1HGCM82633A004352."),
      "a VIN in the user's turn" => suggestion(user_said: "The VIN is 1hgcm82633a004352, send that."),
      "a null byte" => suggestion(summary: "fuel\0economy"),
      "an unknown platform" => suggestion(platform: "windows"),
      "an empty app version" => suggestion(app_version: ""),
      "an app version over 40 characters" => suggestion(app_version: "1" * 41),
      "a suggestion with turn marks" => suggestion(turn_marks: MARKS),
      "a problem with no turn marks field" => problem.except(:turn_marks),
      "marks from more than 5 turns" => problem(turn_marks: [ [ "a" ] ] * 6),
      "more than 100 marks in one turn" => problem(turn_marks: [ [ "a" ] * 101 ]),
      "a mark over 300 characters" => problem(turn_marks: [ [ "a" * 301 ] ]),
      "an unknown field" => suggestion(vin: "1HGCM82633A004352")
    }.each do |what, body|
      send_feedback(body)

      assert_response :bad_request, what
      assert response.parsed_body["error"].present?, what
    end
    assert_equal 0, Feedback.count
  end

  test "car talk that holds no VIN is stored" do
    send_feedback(suggestion(user_said: CarTalk::WITHOUT_A_VIN.join("\n")))

    assert_response :created
  end

  test "each feedback logs its type and none of the user's words" do
    log = capture_log { send_feedback(problem) }

    assert_match(/feedback sent type=problem/, log)
    [ "fuel economy", "disconnecting", "turn_start" ].each { assert_not_includes log, it }
  end

  test "delete my data deletes the install's feedback and leaves another install's" do
    other = register
    send_feedback(suggestion)
    send_feedback(problem, token: other)

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal 0, stored.count
    assert_equal 1, Feedback.count
  end

  test "feedback sent as its install is deleted is unauthorized and leaves no row" do
    deleted_after_authentication { send_feedback(suggestion) }

    assert_response :unauthorized
    assert_equal 0, Feedback.count
  end

  test "an install may send 10 feedbacks a day, and the 11th is refused until the next UTC day" do
    travel_to Time.utc(2026, 12, 14, 9) do
      10.times { send_feedback(suggestion) }
      assert_response :created

      send_feedback(suggestion)

      assert_response :too_many_requests
      assert_equal({ "feedback_today" => 10, "daily_feedback_limit" => 10 }, response.parsed_body)
      assert_equal 10, stored.count
    end
    travel_to Time.utc(2026, 12, 15, 0, 1) do
      send_feedback(suggestion)

      assert_response :created
    end
  end

  test "once all installs together send 200 feedbacks in a UTC day, a new one is refused until the next day" do
    travel_to Time.utc(2026, 12, 14, 18)
    others = Array.new(20) { Install.register.first }
    200.times { |n| others[n % 20].feedbacks.create!(kind: "suggestion", summary: "Show fuel economy.", user_said: "Show it.", app_version: "0.4.1", platform: "android") }

    send_feedback(suggestion)

    assert_response :too_many_requests
    assert_equal({ "why" => "all_installs_limit", "all_installs_daily_feedback_limit" => 200, "all_installs_daily_feedback_bytes" => 3.megabytes }, response.parsed_body)
    assert_empty stored

    travel_to Time.utc(2026, 12, 15, 0, 1)
    send_feedback(suggestion)
    assert_response :created
  end

  test "once all installs together fill a UTC day's bytes, as Postgres keeps them, a new feedback is refused" do
    stub_const(Feedback, :ALL_INSTALLS_DAILY_BYTES, 60.kilobytes) do
      send_feedback(suggestion)
      send_feedback(problem(turn_marks: Array.new(5) { Array.new(20) { incompressible(300) } }), token: register)
      assert_response :created

      send_feedback(suggestion)

      assert_response :too_many_requests
      assert_equal "all_installs_limit", response.parsed_body["why"]
      assert_equal 1, stored.count
    end
  end

  test "one install's daily cap leaves another install free" do
    10.times { send_feedback(suggestion) }

    send_feedback(suggestion, token: register)

    assert_response :created
  end
end
