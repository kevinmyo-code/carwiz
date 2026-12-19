require_relative "boot"
require_relative "../lib/daily_talk_minutes"
require_relative "../lib/daily_turn_limit"
require_relative "../lib/feedback_read_key"
require_relative "../lib/monthly_spend_cap"
require_relative "../lib/request_body_limit"
require_relative "../lib/request_logger"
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
    config.middleware.insert_before 0, RequestBodyLimit
    config.log_tags = [ :request_id ]
    config.middleware.swap Rails::Rack::Logger, RequestLogger, config.log_tags
    config.x.gemini_rest_url = "https://generativelanguage.googleapis.com"
    config.x.gemini_live_url = "wss://generativelanguage.googleapis.com"
    config.x.speech_socket_ping_s = 5
    config.x.speech_socket_silent_s = 15
    config.x.nhtsa_fetch_threads = 2
    config.x.feedback_read_key = FeedbackReadKey.parse(ENV["FEEDBACK_READ_KEY"])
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
    config.x.google_oauth_url = "https://oauth2.googleapis.com"
    config.x.google_iam_url = "https://iamcredentials.googleapis.com"
    config.x.google_token_minter_key = ENV["GOOGLE_TOKEN_MINTER_KEY"].presence
    config.x.vertex_caller_service_account = ENV["VERTEX_CALLER_SERVICE_ACCOUNT"].presence
    config.x.vertex_project = ENV["VERTEX_PROJECT"].presence
    config.x.vertex_region = ENV["VERTEX_REGION"].presence || "global"
    config.x.daily_talk_minutes = DailyTalkMinutes.parse(ENV.fetch("DAILY_TALK_MINUTES", DailyTalkMinutes::DEFAULT))
    config.x.monthly_spend_cap_cents = MonthlySpendCap.parse(ENV.fetch("MONTHLY_SPEND_CAP_CENTS", MonthlySpendCap::DEFAULT))
  end
end
