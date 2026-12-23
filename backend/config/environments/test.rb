Rails.application.configure do
  config.enable_reloading = false
  config.eager_load = ENV["CI"].present?
  config.consider_all_requests_local = true
  config.cache_store = :null_store
  config.action_dispatch.show_exceptions = :rescuable
  config.active_support.deprecation = :stderr
  config.action_controller.raise_on_missing_callback_actions = true
  config.x.vin_hash_key = VinHash.key("test-only-not-a-secret-" * 3)
  config.x.gemini_api_key = "test-gemini-key"
  config.x.cartesia_api_key = "test-cartesia-key"
  config.x.bedrock_token_access_key_id = "AKIDEXAMPLE"
  config.x.bedrock_token_secret_access_key = "test-bedrock-secret"
  config.x.bedrock_consult_access_key_id = "AKIDCONSULTEXAMPLE"
  config.x.bedrock_consult_secret_access_key = "test-bedrock-consult-secret"
  config.x.sync_key_secret = SyncKeySecret.parse("5e" * 32)
  config.x.second_lock_on = true if ENV["SECOND_LOCK_ON"] == "1"
end
