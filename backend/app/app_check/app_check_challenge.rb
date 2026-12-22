class AppCheckChallenge < Data.define(:value)
  PURPOSE = :app_check
  VALID_FOR = 10.minutes

  Invalid = Class.new(StandardError)

  def self.issue(install_id) = new(verifier.generate(install_id, purpose: PURPOSE, expires_in: VALID_FOR))

  def self.verify(value, install_id:)
    raise Invalid, "the challenge is not this install's or has expired" unless verifier.verified(value, purpose: PURPOSE) == install_id
    new(value)
  end

  def self.verifier = Rails.application.message_verifier(PURPOSE)

  def nonce = OpenSSL::Digest::SHA256.digest(value)

  def offer = { challenge: value, nonce: Base64.urlsafe_encode64(nonce, padding: false) }
end
