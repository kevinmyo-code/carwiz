require "test_helper"

class AppCheckPolicyTest < ActionDispatch::IntegrationTest
  include AppCheckFlow

  TODAYS_FIELDS = %w[bedrock cartesia daily_talk_minutes daily_voice_key_limit expires_in monthly_spend_cap_cents resets_at spend_cents_this_month talk_seconds_today voice_keys_today].freeze
  REGISTERED = Time.utc(2027, 1, 15, 0, 0, 0)
  NOON = Time.utc(2027, 1, 15, 12)

  setup do
    travel_to REGISTERED
    @token = register
    travel_to NOON
  end

  def checked(outcome, at:)
    reasons = outcome == :passed ? [] : [ "device_not_trusted" ]
    Install.authenticate(@token).create_app_check!(platform: "android", outcome:, reasons:, evidence: {}, checked_at: at)
  end

  def assert_keys(offered:)
    body = ask_keys(@token)
    assert_response :created
    assert_equal TODAYS_FIELDS + (offered ? %w[app_check] : []), body.keys.sort_by { [ it == "app_check" ? 1 : 0, it ] }
  end

  def assert_refused
    post "/voice_tokens", headers: bearer(@token)

    assert_response :forbidden
    body = response.parsed_body
    assert_equal [ %w[app_check error why], "app_check" ], [ body.keys.sort, body["why"] ]
    assert_equal %w[challenge nonce], body["app_check"].keys.sort
    assert_empty @cartesia.requests
    assert_equal 0, UsageTurn.count + VoiceKeyDay.count

    post "/consults", params: { why: "user_asked", question: "Why?", car: "Civic", codes: [ "P0301" ], facts: "Idle." }, headers: bearer(@token), as: :json

    assert_response :forbidden
    assert_equal [ %w[error why], "app_check" ], [ response.parsed_body.keys.sort, response.parsed_body["why"] ]
    assert_equal 0, Consult.count
  end

  test "with no platform set up the answer holds exactly today's fields, whatever the check" do
    set_up_app_check(android: false, ios: false)

    assert_keys offered: false
    checked(:failed, at: 1.day.ago)
    assert_keys offered: false
  end

  test "one platform set up is enough to offer a check" do
    [ { android: false }, { ios: false } ].each do |missing|
      set_up_app_check(**missing)

      assert_keys offered: true
    end
  end

  [ nil, Date.new(2027, 1, 16) ].each do |enforced_from|
    switch = enforced_from ? "on from the day after the install registered" : "off"

    test "with the switch #{switch} an unchecked install gets keys and an offer" do
      set_up_app_check(enforced_from:)

      assert_keys offered: true
    end

    test "with the switch #{switch} a passed install gets keys and no offer" do
      set_up_app_check(enforced_from:)
      checked(:passed, at: 30.days.ago)

      assert_keys offered: false
    end

    test "with the switch #{switch} an install that did not pass gets keys, and an offer once an hour has gone by" do
      set_up_app_check(enforced_from:)
      %i[failed undecided].each do |outcome|
        check = checked(outcome, at: 1.hour.ago + 1.second)
        assert_keys offered: false

        check.update!(checked_at: 1.hour.ago)
        assert_keys offered: true
        check.destroy!
      end
    end
  end

  [ Date.new(2027, 1, 15), Date.new(2027, 1, 1) ].each do |enforced_from|
    test "with the switch on from #{enforced_from} an install registered on 2027-01-15 needs a pass" do
      set_up_app_check(enforced_from:)
      assert_refused

      %i[failed undecided].each do |outcome|
        check = checked(outcome, at: 1.minute.ago)
        assert_refused
        check.destroy!
      end

      checked(:passed, at: 30.days.ago)
      assert_keys offered: false
    end
  end

  test "an install registered in the last second before the switch's day keeps its keys" do
    set_up_app_check(enforced_from: Date.new(2027, 1, 15))
    Install.authenticate(@token).update!(created_at: REGISTERED - 1.second)

    assert_keys offered: true
  end

  test "a Google Play test device keeps its own refusal and gets no offer" do
    set_up_app_check(enforced_from: Date.new(2027, 1, 1))
    post "/installs", params: { device: "test_lab" }, as: :json
    robot = response.parsed_body["token"]

    %i[get post].each do |verb|
      public_send(verb, "/voice_tokens", headers: bearer(robot))

      assert_response :forbidden
      assert_equal [ %w[error why], "test_device" ], [ response.parsed_body.keys.sort, response.parsed_body["why"] ]
    end
  end

  test "an install that must pass can do so when its home screen opens, before its first call" do
    set_up_app_check(enforced_from: Date.new(2027, 1, 1))
    get "/voice_tokens", headers: bearer(@token)
    assert_response :ok
    offer = response.parsed_body.fetch("app_check")

    assert_equal({ "outcome" => "passed" }, prove_iphone(@token, offer:))
    assert_keys offered: false

    get "/voice_tokens", headers: bearer(@token)
    assert_equal %w[bedrock], response.parsed_body.keys
  end

  test "a refused install that passes with the refusal's own challenge gets keys" do
    set_up_app_check(enforced_from: Date.new(2027, 1, 1))
    post "/voice_tokens", headers: bearer(@token)
    assert_response :forbidden
    offer = response.parsed_body["app_check"]

    assert_equal({ "outcome" => "passed" }, prove_iphone(@token, offer:))
    assert_keys offered: false
  end
end
