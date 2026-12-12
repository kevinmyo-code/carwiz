Rails.application.configure do
  config.enable_reloading = true
  config.eager_load = false
  config.consider_all_requests_local = true
  config.server_timing = true
  config.cache_store = :memory_store
  config.active_support.deprecation = :log
  config.active_record.migration_error = :page_load
  config.active_record.verbose_query_logs = true
  config.action_controller.raise_on_missing_callback_actions = true
  config.x.daily_turn_limit = DailyTurnLimit.parse(ENV.fetch("DAILY_TURN_LIMIT", "20"))
  config.x.vin_hash_key = VinHash.key(ENV.fetch("VIN_HASH_KEY", "development-only-not-a-secret-" * 3))
  config.x.gemini_api_key = ENV["GEMINI_API_KEY"]
end
