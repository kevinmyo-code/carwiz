class AppleRevocation < ApplicationRecord
  def self.queue(user)
    return unless user.provider == "apple"
    return create!(sealed_token: user.sealed_apple_token) if user.sealed_apple_token
    Rails.logger.warn("apple_revoke skipped why=no_token_kept")
    nil
  end
end
