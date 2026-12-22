require "test_helper"

class AppCheckMetricsTest < ActionDispatch::IntegrationTest
  include AppCheckFlow

  KEY = "test-admin-key-0123456789abcdef".freeze
  TODAY = Date.new(2027, 1, 20)

  setup do
    @kept_key = settings.feedback_read_key
    settings.feedback_read_key = KEY
    travel_to TODAY.in_time_zone("UTC") + 15.hours
  end

  teardown { settings.feedback_read_key = @kept_key }

  def app_check
    get "/admin/metrics", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body.fetch("app_check")
  end

  def phone(outcome = nil, reasons = [], active: TODAY, device: :phone, created_at: Time.utc(2027, 1, 1))
    Install.create!(token_digest: SecureRandom.hex, device:, created_at:).tap do |install|
      install.voice_talks.create!(call_id: "call", day: active, seconds: 60) if active
      install.create_app_check!(platform: "android", outcome:, reasons:, evidence: {}, checked_at: Time.current) if outcome
    end
  end

  test "with nothing set up and nobody active the block says so" do
    set_up_app_check(android: false, ios: false)

    assert_equal({
      "platforms" => { "android" => false, "ios" => false }, "enforced_from" => nil,
      "active_7d" => { "passed" => 0, "failed" => 0, "undecided" => 0, "unchecked" => 0 }, "top_reasons_7d" => [], "registered_since_enforced" => nil
    }, app_check)
  end

  test "active people count by standing, with the five commonest reasons among those that did not pass" do
    set_up_app_check(ios: false)
    2.times { phone(:passed) }
    3.times { phone(:failed, %w[device_not_trusted wrong_nonce]) }
    phone(:failed, %w[device_not_trusted])
    phone(:undecided, %w[google_busy])
    %w[c_word b_word a_word].each { phone(:undecided, [ it ]) }
    phone
    phone(:failed, %w[wrong_app], active: TODAY - 7)
    phone(:failed, %w[wrong_app], active: nil)
    phone(:failed, %w[wrong_app], device: :test_lab)

    block = app_check

    assert_equal({ "android" => true, "ios" => false }, block["platforms"])
    assert_equal({ "passed" => 2, "failed" => 4, "undecided" => 4, "unchecked" => 1 }, block["active_7d"])
    assert_equal [ [ "device_not_trusted", 4 ], [ "wrong_nonce", 3 ], [ "a_word", 1 ], [ "b_word", 1 ], [ "c_word", 1 ] ], block["top_reasons_7d"].map { it.values_at("reason", "phones") }
  end

  test "once the switch has a date, people registered from that day on count with how many passed and why the others did not" do
    set_up_app_check(enforced_from: Date.new(2027, 1, 15))
    phone(:passed, active: nil, created_at: Time.utc(2027, 1, 14, 23, 59, 59))
    phone(:passed, active: nil, created_at: Time.utc(2027, 1, 15))
    phone(:failed, %w[wrong_app], active: nil, created_at: Time.utc(2027, 1, 16))
    phone(active: nil, created_at: Time.utc(2027, 1, 16))
    phone(:passed, active: nil, device: :test_lab, created_at: Time.utc(2027, 1, 16))

    assert_equal [ "2027-01-15", { "phones" => 3, "passed" => 1, "top_reasons" => [ { "reason" => "wrong_app", "phones" => 1 } ] } ], app_check.values_at("enforced_from", "registered_since_enforced")
  end

  test "a phone that the switch refuses is never active, and still shows with its reason" do
    set_up_app_check(enforced_from: TODAY)
    report(register, "play_store_not_found")

    block = app_check

    assert_equal 0, block["active_7d"].values.sum
    assert_equal({ "phones" => 1, "passed" => 0, "top_reasons" => [ { "reason" => "phone_play_store_not_found", "phones" => 1 } ] }, block["registered_since_enforced"])
  end

  test "the dashboard page has an app check section" do
    get "/admin"

    assert_includes response.body, "<h2>App check</h2>"
  end
end
