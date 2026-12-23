class CarBuilderTarget < Data.define(:url, :secret)
  SECRET = /\A\h{64}\z/

  def self.parse(url, secret)
    return nil if url.blank? && secret.blank?
    raise ArgumentError, "CAR_BUILDER_URL must be an https address when CAR_BUILDER_SECRET is set" unless url.to_s.match?(%r{\Ahttps://[^\s/?#]+\z})
    raise ArgumentError, "CAR_BUILDER_SECRET must be 64 hex characters when CAR_BUILDER_URL is set" unless secret.to_s.match?(SECRET)
    new(url:, secret: [ secret ].pack("H*"))
  end

  def sign(*parts) = [ OpenSSL::HMAC.digest("SHA256", secret, parts.join("\n")) ].pack("m0").tr("+/", "-_").delete("=")

  def signed?(signature, *parts) = signature.is_a?(String) && ActiveSupport::SecurityUtils.secure_compare(signature, sign(*parts))
end
