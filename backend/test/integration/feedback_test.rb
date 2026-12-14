require "test_helper"

class FeedbackTest < ActionDispatch::IntegrationTest
  include CapturedLog
  include DeletionRace

  MARKS = [ [ "turn_start state=listening via=vad", "end_of_turn reason=model after_last_word_ms=420" ], [ "stt_final ms=180 chars=40" ] ].freeze

  setup do
    @token = register
    @install = Install.authenticate(@token)
  end

  def suggestion(**fields)
    {
      type: "suggestion",
      summary: "Show fuel economy in the app.",
      user_words: [ "I have a suggestion: the app should show my fuel economy.", "Yes, send it." ],
      app_version: "0.4.1",
      platform: "android"
    }.merge(fields)
  end

  def problem(**fields) = suggestion(type: "problem", summary: "The app keeps disconnecting from the adapter.", turn_marks: MARKS, **fields)

  def send_feedback(body, token: @token)
    post "/feedback", params: body, headers: bearer(token), as: :json
  end

  def stored = Feedback.where(install_id: @install.id)

  test "a suggestion is stored with its summary, words, version, and platform, and no turn marks" do
    send_feedback(suggestion)

    assert_response :created
    row = stored.sole
    assert_equal [ "suggestion", "Show fuel economy in the app.", suggestion[:user_words], "0.4.1", "android", nil ],
      [ row.kind, row.summary, row.user_words, row.app_version, row.platform, row.turn_marks ]
  end

  test "a problem is stored with the turn marks it carries" do
    send_feedback(problem)

    assert_response :created
    row = stored.sole
    assert_equal [ "problem", MARKS ], [ row.kind, row.turn_marks ]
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
      "no user words" => suggestion(user_words: []),
      "more than 4 user turns" => suggestion(user_words: %w[a b c d e]),
      "user words over 2,000 characters in one turn" => suggestion(user_words: [ "a" * 2_001 ]),
      "user words that are not text" => suggestion(user_words: [ 42 ]),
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

  test "each feedback logs its type and none of the user's words" do
    log = capture_log { send_feedback(problem) }

    assert_match(/feedback sent type=problem/, log)
    [ "fuel economy", "disconnecting", "Yes, send it", "turn_start" ].each { assert_not_includes log, it }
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
end
