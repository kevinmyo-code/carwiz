require "test_helper"
require "open3"

class BootTest < ActiveSupport::TestCase
  PRODUCTION = {
    "RAILS_ENV" => "production",
    "DATABASE_URL" => "postgres://postgres@127.0.0.1:1/backend_production",
    "SECRET_KEY_BASE" => "test-only-not-a-secret",
    "DAILY_TURN_LIMIT" => "5"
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

  test "production reads the daily turn limit from DAILY_TURN_LIMIT" do
    out, err, status = boot(PRODUCTION.merge("DAILY_TURN_LIMIT" => "7"), "print Rails.configuration.x.daily_turn_limit")

    assert status.success?, err
    assert_equal "7", out
  end

  test "a daily turn limit below 1 refuses to boot" do
    %w[0 -1].each do |limit|
      _, err, status = boot(PRODUCTION.merge("DAILY_TURN_LIMIT" => limit), "print Rails.configuration.x.daily_turn_limit")

      refute status.success?, limit
      assert_match "DAILY_TURN_LIMIT", err
    end
  end
end
