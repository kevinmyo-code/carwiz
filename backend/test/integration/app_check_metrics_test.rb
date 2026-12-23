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

  def metrics
    get "/admin/metrics", headers: { "X-Otto-Admin-Key" => KEY }
    response.parsed_body
  end

  def app_check = metrics.fetch("app_check")

  def people_and_robots = metrics["users"].values_at("total", "robots")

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
      "active_7d" => { "passed" => 0, "failed" => 0, "undecided" => 0, "unchecked" => 0, "robots" => 0 }, "top_reasons_7d" => [], "registered_since_enforced" => nil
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
    assert_equal({ "passed" => 2, "failed" => 4, "undecided" => 4, "unchecked" => 1, "robots" => 0 }, block["active_7d"])
    assert_equal [ [ "device_not_trusted", 4 ], [ "wrong_nonce", 3 ], [ "a_word", 1 ], [ "b_word", 1 ], [ "c_word", 1 ] ], block["top_reasons_7d"].map { it.values_at("reason", "phones") }
  end

  test "an active phone that the check marked counts as a robot, not by its outcome, and its reasons still show" do
    phone(:failed, %w[app_not_evaluated device_not_trusted], created_at: Time.current)
    phone(:undecided, %w[phone_api_not_available], created_at: Time.current)
    phone(:undecided, %w[phone_api_not_available], created_at: Time.current, active: nil)
    phone(:failed, %w[wrong_nonce], created_at: Time.current)
    phone(created_at: Time.current)

    block = app_check

    assert_equal({ "passed" => 0, "failed" => 1, "undecided" => 0, "unchecked" => 1, "robots" => 2 }, block["active_7d"])
    assert_equal [ [ "app_not_evaluated", 1 ], [ "device_not_trusted", 1 ], [ "phone_api_not_available", 1 ], [ "wrong_nonce", 1 ] ], block["top_reasons_7d"].map { it.values_at("reason", "phones") }
  end

  test "each sign of a robot marks a new phone" do
    signs = %w[device_not_trusted phone_api_not_available phone_play_store_not_found phone_play_services_not_found phone_play_store_account_not_found]

    signs.each.with_index(1) do |sign, robots|
      phone(:undecided, [ sign ], created_at: Time.current)

      assert_equal [ 0, robots ], people_and_robots, sign
    end
  end

  test "a reason that a person's new phone can show marks nobody" do
    android = %w[app_not_recognized app_not_evaluated wrong_package wrong_nonce token_unreadable google_refused google_busy google_unreachable backend_busy
      phone_network_error phone_too_many_requests phone_google_server_unavailable phone_client_transient_error phone_internal_error phone_prover_timed_out
      phone_play_store_version_outdated phone_play_services_version_outdated phone_cannot_bind_to_service]
    iphone = %w[not_set_up untrusted_certificate wrong_app development_build not_a_store_build attestation_unreadable
      phone_app_attest_unsupported phone_feature_unsupported phone_server_unavailable phone_invalid_key]

    (android + iphone).each.with_index(1) do |reason, people|
      phone(:undecided, [ reason ], created_at: Time.current)

      assert_equal [ people, 0 ], people_and_robots, reason
    end
  end

  test "a phone with no Google Play is a robot on its first day, and a person once it is checked again a day or more after it registered" do
    token = register

    [ 0.hours, 23.hours ].each do |later|
      travel later
      report(token, "play_store_not_found")
      assert_equal [ 0, 1 ], people_and_robots
    end

    travel 1.hour
    assert_equal [ 0, 1 ], people_and_robots

    report(token, "play_store_not_found")
    assert_equal [ 1, 0 ], people_and_robots
  end

  test "a phone that first reports no Google Play is a person as soon as it passes" do
    token = register
    report(token, "play_store_not_found")
    assert_equal [ 0, 1 ], people_and_robots

    travel 1.hour
    prove_android(token)

    assert_equal [ 1, 0 ], people_and_robots
    assert_equal({ "passed" => 1, "failed" => 0, "undecided" => 0, "unchecked" => 0, "robots" => 0 }, app_check["active_7d"])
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
