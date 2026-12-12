Rails.application.configure do
  config.enable_reloading = false
  config.eager_load = true
  config.consider_all_requests_local = false
  config.assume_ssl = true
  config.force_ssl = true
  config.log_tags = [ :request_id ]
  config.logger = ActiveSupport::TaggedLogging.logger(STDOUT)
  config.log_level = :info
  config.silence_healthcheck_path = "/up"
  config.active_support.report_deprecations = false
  config.active_record.dump_schema_after_migration = false
  config.active_record.attributes_for_inspect = [ :id ]
  config.x.daily_turn_limit = DailyTurnLimit.parse(ENV.fetch("DAILY_TURN_LIMIT"))
  config.x.vin_hash_key = VinHash.key(ENV.fetch("VIN_HASH_KEY"))
  config.x.gemini_api_key = ENV.fetch("GEMINI_API_KEY").presence || raise(KeyError, "GEMINI_API_KEY is empty")
end
