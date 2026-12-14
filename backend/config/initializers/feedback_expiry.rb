Rails.application.config.after_initialize { FeedbackExpiry.start if defined?(Rails::Server) }
