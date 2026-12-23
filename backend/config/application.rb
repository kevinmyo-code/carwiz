require_relative "boot"
require_relative "../lib/app_check_enforced_from"
require_relative "../lib/app_versions"
require_relative "../lib/apple_sign_in_key"
require_relative "../lib/apple_team_id"
require_relative "../lib/car_builder_target"
require_relative "../lib/daily_talk_minutes"
require_relative "../lib/fcm_account"
require_relative "../lib/feedback_issues_target"
require_relative "../lib/feedback_read_key"
require_relative "../lib/monthly_spend_cap"
require_relative "../lib/google_service_account"
require_relative "../lib/request_body_limit"
require_relative "../lib/request_logger"
require_relative "../lib/sign_in_provider"
require_relative "../lib/sync_key_secret"
require_relative "../lib/unparsed_body"
require_relative "../lib/vin_hash"

require "rails"
require "active_model/railtie"
require "active_job/railtie"
require "active_record/railtie"
require "action_controller/railtie"
require "action_view/railtie"
require "rails/test_unit/railtie"

Bundler.require(*Rails.groups)

module Backend
  class Application < Rails::Application
    config.load_defaults 8.1

    config.api_only = true
    config.action_controller.wrap_parameters_by_default = false
    config.middleware.insert_before 0, UnparsedBody
    config.middleware.insert_before 0, RequestBodyLimit
    config.log_tags = [ :request_id ]
    config.action_dispatch.ip_spoofing_check = false
    config.middleware.swap Rails::Rack::Logger, RequestLogger, config.log_tags
    config.x.gemini_rest_url = "https://generativelanguage.googleapis.com"
    config.x.nhtsa_fetch_threads = 2
    config.x.second_lock_on = false
    config.x.feedback_read_key = FeedbackReadKey.parse(ENV["FEEDBACK_READ_KEY"])
    config.x.github_api_url = "https://api.github.com"
    config.x.feedback_issues = FeedbackIssuesTarget.parse(ENV["FEEDBACK_ISSUES_TOKEN"], ENV["FEEDBACK_ISSUES_REPO"])
    config.x.cartesia_url = "https://api.cartesia.ai"
    config.x.cartesia_api_key = ENV["CARTESIA_API_KEY"].presence
    config.x.cartesia_admin_api_key = ENV["CARTESIA_ADMIN_API_KEY"].presence
    config.x.cost_explorer_url = "https://ce.us-east-1.amazonaws.com"
    config.x.aws_cost_access_key_id = ENV["AWS_COST_ACCESS_KEY_ID"].presence
    config.x.aws_cost_secret_access_key = ENV["AWS_COST_SECRET_ACCESS_KEY"].presence
    config.x.bedrock_region = "us-east-2"
    config.x.bedrock_runtime_url = "https://bedrock-runtime.#{config.x.bedrock_region}.amazonaws.com"
    config.x.bedrock_token_access_key_id = ENV["BEDROCK_TOKEN_ACCESS_KEY_ID"].presence
    config.x.bedrock_token_secret_access_key = ENV["BEDROCK_TOKEN_SECRET_ACCESS_KEY"].presence
    config.x.bedrock_consult_access_key_id = ENV["BEDROCK_CONSULT_ACCESS_KEY_ID"].presence
    config.x.bedrock_consult_secret_access_key = ENV["BEDROCK_CONSULT_SECRET_ACCESS_KEY"].presence
    config.x.daily_talk_minutes = DailyTalkMinutes.parse(ENV.fetch("DAILY_TALK_MINUTES", DailyTalkMinutes::DEFAULT))
    config.x.monthly_spend_cap_cents = MonthlySpendCap.parse(ENV.fetch("MONTHLY_SPEND_CAP_CENTS", MonthlySpendCap::DEFAULT))
    config.x.sign_in_providers = SignInProvider.table(ENV)
    config.x.sync_key_secret = SyncKeySecret.parse(ENV["SYNC_KEY_SECRET"])
    config.x.app_versions = AppVersions.table(ENV)
    config.x.google_oauth_url = "https://oauth2.googleapis.com"
    config.x.play_integrity_url = "https://playintegrity.googleapis.com"
    config.x.play_integrity_account = GoogleServiceAccount.parse(ENV["PLAY_INTEGRITY_SERVICE_ACCOUNT"], name: "PLAY_INTEGRITY_SERVICE_ACCOUNT")
    config.x.app_attest_root = OpenSSL::X509::Certificate.new(File.read(File.expand_path("apple_app_attestation_root_ca.crt", __dir__)))
    config.x.apple_team_id = AppleTeamId.parse(ENV["APPLE_TEAM_ID"])
    config.x.apple_id_url = "https://appleid.apple.com"
    config.x.apple_sign_in_key = AppleSignInKey.parse(key_id: ENV["APPLE_SIGN_IN_KEY_ID"], pem: ENV["APPLE_SIGN_IN_KEY"], team_id: config.x.apple_team_id)
    config.x.app_check_enforced_from = AppCheckEnforcedFrom.parse(ENV["APP_CHECK_ENFORCED_FROM"], every_platform_set_up: [ config.x.play_integrity_account, config.x.apple_team_id ].all?)
    config.x.car_builder = CarBuilderTarget.parse(ENV["CAR_BUILDER_URL"], ENV["CAR_BUILDER_SECRET"])
    config.x.fcm_url = "https://fcm.googleapis.com"
    config.x.fcm_account = FcmAccount.parse(ENV["FCM_SERVICE_ACCOUNT_JSON"])
  end
end
