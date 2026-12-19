Rails.application.configure do
  config.enable_reloading = false
  config.eager_load = ENV["CI"].present?
  config.consider_all_requests_local = true
  config.cache_store = :null_store
  config.action_dispatch.show_exceptions = :rescuable
  config.active_support.deprecation = :stderr
  config.action_controller.raise_on_missing_callback_actions = true
  config.x.daily_turn_limit = 3
  config.x.vin_hash_key = VinHash.key("test-only-not-a-secret-" * 3)
  config.x.gemini_api_key = "test-gemini-key"
  config.x.cartesia_api_key = "test-cartesia-key"
  config.x.bedrock_token_access_key_id = "AKIDEXAMPLE"
  config.x.bedrock_token_secret_access_key = "test-bedrock-secret"
  config.x.bedrock_consult_access_key_id = "AKIDCONSULTEXAMPLE"
  config.x.bedrock_consult_secret_access_key = "test-bedrock-consult-secret"
  config.x.google_token_minter_key = { type: "service_account", client_email: "otto-token-minter@otto-test.iam.gserviceaccount.com", private_key_id: "test-key-id", private_key: OpenSSL::PKey::RSA.new(2048).to_pem }.to_json
  config.x.vertex_caller_service_account = "otto-vertex-caller@otto-test.iam.gserviceaccount.com"
  config.x.vertex_project = "otto-test"
  config.x.speech_socket_ping_s = 0.2
  config.x.speech_socket_silent_s = 1
end
