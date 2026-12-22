module AppleRevoker
  module_function

  def revoke_now(queued)
    apple = AppleTokens.configured
    apple ? revoke(queued, apple) : log_not_configured
  end

  def revoke_queued
    apple = AppleTokens.configured
    return log_not_configured unless apple
    AppleRevocation.find_each { break unless revoke(it, apple) }
  end

  def revoke(queued, apple)
    apple.revoke(AppleTokenSeal.open(queued.sealed_token))
    queued.destroy!
    Rails.logger.info("apple_revoke outcome=revoked")
    true
  rescue AppleTokenSeal::DoesNotOpen
    queued.destroy!
    Rails.logger.error("apple_revoke outcome=dropped why=does_not_open")
    true
  rescue StandardError => e
    Rails.logger.warn("apple_revoke outcome=kept why=#{e.class}")
    e.is_a?(AppleTokens::Refused)
  end

  def log_not_configured = Rails.logger.warn("apple_revoke skipped why=not_configured queued=#{AppleRevocation.count}")
end
