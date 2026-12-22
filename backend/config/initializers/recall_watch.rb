Rails.application.config.after_initialize do
  next unless defined?(Rails::Server)
  settings = Rails.configuration.x
  next Rails.logger.warn("push off: FCM_SERVICE_ACCOUNT_JSON is not set") unless settings.fcm_account
  RecallWatch.start(FcmSender.new(settings.fcm_account, oauth_url: settings.google_oauth_url, fcm_url: settings.fcm_url))
end
