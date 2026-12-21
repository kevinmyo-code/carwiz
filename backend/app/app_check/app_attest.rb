class AppAttest
  BUNDLE_ID = "com.kevinmyo.otto"

  def self.configured(config = Rails.configuration.x)
    team_id = config.apple_team_id
    team_id && new(app_id: "#{team_id}.#{BUNDLE_ID}", root: config.app_attest_root)
  end

  def initialize(app_id:, root:)
    @app_id = app_id
    @root = root
  end

  def judge(proof, nonce:, at: Time.current)
    attestation = AppAttestObject.parse(proof.object)
    AppCheckVerdict.judged(reasons(attestation, proof.key_id, nonce, at), attestation.authenticator.evidence)
  rescue AppAttestObject::Unreadable => e
    AppCheckVerdict.judged([ "attestation_unreadable" ], { unreadable: e.message })
  end

  private

  def reasons(attestation, key_id, nonce, at)
    authenticator = attestation.authenticator
    [
      ("untrusted_certificate" unless attestation.issued_by?(@root, at)),
      ("wrong_nonce" unless attestation.signed_nonce == OpenSSL::Digest::SHA256.digest(authenticator.bytes + nonce)),
      ("wrong_key" unless attestation.key_digest == key_id),
      ("wrong_app" unless authenticator.app_id_digest == OpenSSL::Digest::SHA256.digest(@app_id)),
      ("counter_not_zero" unless authenticator.counter.zero?),
      ("development_build" if authenticator.environment == AuthenticatorData::DEVELOPMENT),
      ("not_a_store_build" if authenticator.from_outside_the_stores?),
      ("wrong_credential" unless authenticator.credential_id == key_id)
    ].compact
  end
end
