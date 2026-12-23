require "test_helper"
require "open3"

class BootTest < ActiveSupport::TestCase
  PRODUCTION = {
    "RAILS_ENV" => "production",
    "DATABASE_URL" => "postgres://postgres@127.0.0.1:1/backend_production",
    "SECRET_KEY_BASE" => "test-only-not-a-secret",
    "VIN_HASH_KEY" => "test-only-not-a-secret-" * 3,
    "GEMINI_API_KEY" => "test-only-not-a-key"
  }.freeze

  def boot(env, script)
    Open3.capture3({ "CI" => nil, "DATABASE_URL" => nil }.merge(env), RbConfig.ruby, "bin/rails", "runner", script, chdir: Rails.root.to_s)
  end

  test "development and test boot without DATABASE_URL" do
    { "development" => "backend_development", "test" => "backend_test" }.each do |environment, database|
      out, err, status = boot({ "RAILS_ENV" => environment }, "print ActiveRecord::Base.connection_db_config.database")

      assert status.success?, err
      assert_equal database, out
    end
  end

  test "production refuses to boot without DATABASE_URL" do
    _, err, status = boot(PRODUCTION.merge("DATABASE_URL" => nil), "print ActiveRecord::Base.connection_db_config.database")

    refute status.success?
    assert_match "DATABASE_URL", err
  end

  test "production reads the daily talk minutes from DAILY_TALK_MINUTES and gives 30 without it" do
    [ [ "45", "45" ], [ nil, "30" ] ].each do |minutes, read|
      out, err, status = boot(PRODUCTION.merge("DAILY_TALK_MINUTES" => minutes), "print Rails.configuration.x.daily_talk_minutes")

      assert status.success?, err
      assert_equal read, out
    end
  end

  test "daily talk minutes below 1 refuse to boot" do
    _, err, status = boot(PRODUCTION.merge("DAILY_TALK_MINUTES" => "0"), "print Rails.configuration.x.daily_talk_minutes")

    refute status.success?
    assert_match "DAILY_TALK_MINUTES", err
  end

  test "production reads the VIN hash key from VIN_HASH_KEY" do
    out, err, status = boot(PRODUCTION, "print Rails.configuration.x.vin_hash_key")

    assert status.success?, err
    assert_equal PRODUCTION["VIN_HASH_KEY"], out
  end

  test "production refuses to boot without a VIN hash key of at least 64 characters" do
    [ nil, "", "k" * 63 ].each do |key|
      _, err, status = boot(PRODUCTION.merge("VIN_HASH_KEY" => key), "print Rails.configuration.x.vin_hash_key")

      refute status.success?, key.inspect
      assert_match "VIN_HASH_KEY", err
      refute_includes err, key if key.present?
    end
  end

  test "production logs at info even when RAILS_LOG_LEVEL asks for debug" do
    out, err, status = boot(PRODUCTION.merge("RAILS_LOG_LEVEL" => "debug"), "print Rails.logger.level")

    assert status.success?, err
    assert_equal Logger::INFO.to_s, out
  end

  test "production refuses to boot without GEMINI_API_KEY" do
    [ nil, "" ].each do |key|
      _, err, status = boot(PRODUCTION.merge("GEMINI_API_KEY" => key), "print Rails.configuration.x.gemini_api_key")

      refute status.success?, key.inspect
      assert_match "GEMINI_API_KEY", err
    end
  end

  test "a feedback read key shorter than 32 bytes refuses to boot" do
    [ "short", "k" * 31 ].each do |key|
      _, err, status = boot(PRODUCTION.merge("FEEDBACK_READ_KEY" => key), "print Rails.configuration.x.feedback_read_key")

      refute status.success?, key
      assert_match "FEEDBACK_READ_KEY", err
    end
  end

  test "a feedback read key of 32 bytes or none boots" do
    { "k" * 32 => "k" * 32, nil => "", "" => "" }.each do |key, read|
      out, err, status = boot(PRODUCTION.merge("FEEDBACK_READ_KEY" => key), "print Rails.configuration.x.feedback_read_key.to_s")

      assert status.success?, err
      assert_equal read, out
    end
  end

  test "the app check is off without its settings" do
    out, err, status = boot(PRODUCTION.merge("PLAY_INTEGRITY_SERVICE_ACCOUNT" => "", "APPLE_TEAM_ID" => nil, "APP_CHECK_ENFORCED_FROM" => ""), "x = Rails.configuration.x; p [ x.play_integrity_account, x.apple_team_id, x.app_check_enforced_from ]")

    assert status.success?, err
    assert_equal "[nil, nil, nil]", out.strip
  end

  test "production reads the app check's service account, team, and date" do
    out, err, status = boot(PRODUCTION.merge(app_check_settings), "x = Rails.configuration.x; p [ x.play_integrity_account.client_email, x.play_integrity_account.private_key_id, x.play_integrity_account.private_key.private?, x.apple_team_id, x.app_check_enforced_from.iso8601 ]")

    assert status.success?, err
    assert_equal [ "app-check@example.com", "key-1", true, "ABCDE12345", "2027-01-15" ].inspect, out.strip
  end

  test "a malformed app check setting refuses to boot, names itself, and never prints its value" do
    key = JSON.parse(app_check_settings["PLAY_INTEGRITY_SERVICE_ACCOUNT"])
    {
      "PLAY_INTEGRITY_SERVICE_ACCOUNT" => [ "value-sentinel", key.except("private_key_id").to_json ],
      "APPLE_TEAM_ID" => [ "value-sentinel" ],
      "APP_CHECK_ENFORCED_FROM" => [ "2027-02-30" ]
    }.each do |name, values|
      values.each { |value| assert_refuses_to_boot(app_check_settings.merge(name => value), naming: name, hiding: [ value, "value-sentinel", key["private_key"] ]) }
    end
  end

  test "the app check's date refuses to boot unless both phones are set up" do
    %w[PLAY_INTEGRITY_SERVICE_ACCOUNT APPLE_TEAM_ID].each do |missing|
      assert_refuses_to_boot(app_check_settings.merge(missing => nil), naming: "APP_CHECK_ENFORCED_FROM")
    end
  end

  def app_check_settings
    @app_check_settings ||= {
      "PLAY_INTEGRITY_SERVICE_ACCOUNT" => { client_email: "app-check@example.com", private_key_id: "key-1", private_key: OpenSSL::PKey::RSA.generate(2048).to_pem }.to_json,
      "APPLE_TEAM_ID" => "ABCDE12345",
      "APP_CHECK_ENFORCED_FROM" => "2027-01-15"
    }
  end

  def assert_refuses_to_boot(settings, naming:, hiding: [])
    out, err, status = boot(PRODUCTION.merge(settings), "print :booted")

    refute status.success?, naming
    assert_match(/#{naming} (must|needs)/, err)
    hiding.each { refute_includes out + err, it }
  end

  test "the apple sign-in key is off without its settings" do
    { nil => nil, "" => "", " " => " " }.each do |key_id, key|
      out, err, status = boot(PRODUCTION.merge("APPLE_SIGN_IN_KEY_ID" => key_id, "APPLE_SIGN_IN_KEY" => key, "APPLE_TEAM_ID" => nil), "p Rails.configuration.x.apple_sign_in_key")

      assert status.success?, err
      assert_equal "nil", out.strip
    end
  end

  test "production reads the apple sign-in key" do
    out, err, status = boot(PRODUCTION.merge(apple_key_settings), "k = Rails.configuration.x.apple_sign_in_key; p [ k.team_id, k.key_id, k.private_key.private?, k.private_key.group.curve_name ]")

    assert status.success?, err
    assert_equal [ "ABCDE12345", "KEY1234567", true, "prime256v1" ].inspect, out.strip
  end

  test "a partial or malformed apple sign-in key refuses to boot, names the setting, and never prints its value" do
    good = apple_key_settings["APPLE_SIGN_IN_KEY"]
    hidden = good.lines[1].strip
    {
      "APPLE_SIGN_IN_KEY_ID" => [ nil, "short-sentinel", "key1234567" ],
      "APPLE_SIGN_IN_KEY" => [ nil, "value-sentinel", good.lines.first(2).join, OpenSSL::PKey::EC.new(good).public_to_pem, pem(OpenSSL::PKey::EC.generate("secp384r1")), pem(OpenSSL::PKey::RSA.generate(2048)) ],
      "APPLE_TEAM_ID" => [ nil ]
    }.each do |name, values|
      values.each do |value|
        naming = name == "APPLE_TEAM_ID" ? "APPLE_SIGN_IN_KEY" : name
        assert_refuses_to_boot(apple_key_settings.merge(name => value), naming:, hiding: [ hidden, value&.lines&.at(1)&.strip, "sentinel" ].compact)
      end
    end
  end

  def pem(key) = key.private_to_pem

  def apple_key_settings
    @apple_key_settings ||= { "APPLE_SIGN_IN_KEY_ID" => "KEY1234567", "APPLE_SIGN_IN_KEY" => pem(OpenSSL::PKey::EC.generate("prime256v1")), "APPLE_TEAM_ID" => "ABCDE12345" }
  end

  test "production reads the anthropic phone sign-in from ANTHROPIC_PHONE_SIGN_IN" do
    secret = { organization_id: "6b1f0c1e-52a4-4c0b-9a55-0d6f6c1f3a7e", federation_rule_id: "fdrl_01Test", private_key: pem(OpenSSL::PKey::EC.generate("prime256v1")) }.to_json
    { secret => "fdrl_01Test", nil => "" }.each do |value, read|
      out, err, status = boot(PRODUCTION.merge("ANTHROPIC_PHONE_SIGN_IN" => value), "print Rails.configuration.x.anthropic_phone_sign_in&.federation_rule_id")

      assert status.success?, err
      assert_equal read, out
    end
  end

  test "a malformed anthropic phone sign-in refuses to boot and is not printed" do
    assert_refuses_to_boot({ "ANTHROPIC_PHONE_SIGN_IN" => { private_key: "sentinel" }.to_json }, naming: "ANTHROPIC_PHONE_SIGN_IN", hiding: [ "sentinel" ])
  end

  test "production reads the feedback issue target from FEEDBACK_ISSUES_TOKEN and FEEDBACK_ISSUES_REPO, and boots without both" do
    { [ "test-issues-token", "owner/reports" ] => "owner/reports", [ nil, nil ] => "" }.each do |(token, repo), read|
      out, err, status = boot(PRODUCTION.merge("FEEDBACK_ISSUES_TOKEN" => token, "FEEDBACK_ISSUES_REPO" => repo), "print Rails.configuration.x.feedback_issues&.repo.to_s")

      assert status.success?, err
      assert_equal read, out
    end
  end

  test "a feedback issue token without an owner/name repo refuses to boot and does not print the token" do
    [ nil, "reports" ].each do |repo|
      _, err, status = boot(PRODUCTION.merge("FEEDBACK_ISSUES_TOKEN" => "test-issues-token", "FEEDBACK_ISSUES_REPO" => repo), "print 1")

      refute status.success?, repo.inspect
      assert_match "FEEDBACK_ISSUES_REPO", err
      refute_includes err, "test-issues-token"
    end
  end

  test "a sync key secret of 64 hex characters or none boots" do
    { "0aF9" * 16 => "0af9" * 16, nil => "", "" => "" }.each do |secret, read|
      out, err, status = boot(PRODUCTION.merge("SYNC_KEY_SECRET" => secret), "print Rails.configuration.x.sync_key_secret.to_s.unpack1('H*')")

      assert status.success?, err
      assert_equal read, out
    end
  end

  test "a malformed sync key secret refuses to boot and is not printed" do
    [ "a1" * 31, "a1" * 33, "g1" * 32, "#{"a1" * 32}\n" ].each do |secret|
      out, err, status = boot(PRODUCTION.merge("SYNC_KEY_SECRET" => secret), "print Rails.configuration.x.sync_key_secret")

      refute status.success?, secret.inspect
      assert_match "SYNC_KEY_SECRET", err
      refute_includes out + err, secret.first(16)
    end
  end
end
