Rails.application.config.after_initialize do
  next unless defined?(Rails::Server)
  account = Rails.configuration.x.fcm_account
  next Rails.logger.warn("push off: FCM_SERVICE_ACCOUNT_JSON is not set") unless account
  RecallWatch.start(FcmSender.new(account))
end
