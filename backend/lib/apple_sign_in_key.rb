require "openssl"

AppleSignInKey = Data.define(:team_id, :key_id, :private_key) do
  def self.parse(key_id:, pem:, team_id:)
    return nil if key_id.blank? && pem.blank?
    raise ArgumentError, "APPLE_SIGN_IN_KEY_ID must be 10 characters, A to Z and 0 to 9, when APPLE_SIGN_IN_KEY is set" unless key_id.to_s.match?(self::KEY_ID)
    private_key = p256(pem)
    raise ArgumentError, "APPLE_SIGN_IN_KEY needs APPLE_TEAM_ID, the team that the key belongs to" if team_id.blank?
    new(team_id:, key_id:, private_key:)
  end

  def self.p256(pem)
    key = OpenSSL::PKey::EC.new(pem.to_s, "")
    raise OpenSSL::PKey::ECError unless key.private? && key.group.curve_name == "prime256v1"
    key
  rescue OpenSSL::PKey::PKeyError
    raise ArgumentError, "APPLE_SIGN_IN_KEY must be the whole .p8 file of a Sign in with Apple key, a P-256 private key, when APPLE_SIGN_IN_KEY_ID is set", cause: nil
  end
end

AppleSignInKey::KEY_ID = /\A[A-Z0-9]{10}\z/
