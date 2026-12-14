Rails.application.config.after_initialize { DailyExpiry.start if defined?(Rails::Server) }
