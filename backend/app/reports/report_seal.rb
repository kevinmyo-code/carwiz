class ReportSeal < Data.define(:fingerprint, :sealed_at, :app_confirmed)
  PURPOSE = :report_seal
  FINGERPRINT = /\A[0-9a-f]{64}\z/
  LONGEST = 1_000

  Invalid = Class.new(StandardError)

  def self.fingerprint!(value)
    raise Invalid, "sha256 must be 64 lowercase hex characters" unless value.is_a?(String) && value.match?(FINGERPRINT)
    value
  end

  def self.read(token)
    return unless token.is_a?(String) && token.length <= LONGEST
    fields = verifier.verified(token, purpose: PURPOSE)
    fields && new(fingerprint: fields["sha256"], sealed_at: Time.iso8601(fields["sealed_at"]), app_confirmed: fields["app_confirmed"])
  end

  def self.verifier = Rails.application.message_verifier(PURPOSE)

  def token = self.class.verifier.generate({ "sha256" => fingerprint, "sealed_at" => sealed_at.utc.iso8601, "app_confirmed" => app_confirmed }, purpose: PURPOSE)

  def covers?(other) = fingerprint == other
end
