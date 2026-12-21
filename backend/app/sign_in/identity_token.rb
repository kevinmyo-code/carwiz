module IdentityToken
  ALGORITHM = "RS256"
  LEEWAY_S = 60
  MAX_BYTES = 8_192
  MAX_SUBJECT_LENGTH = 255
  REQUIRED_CLAIMS = %w[iss aud sub exp iat nonce].freeze

  Invalid = Class.new(StandardError)
  Identity = Data.define(:provider, :subject)

  module_function

  def verify(raw, provider:, nonce_digest:, keys:)
    raise Invalid, "the token is longer than #{MAX_BYTES} bytes" if raw.bytesize > MAX_BYTES
    token = JWT::EncodedToken.new(raw)
    token.verify_signature!(algorithm: ALGORITHM, key: signing_key(token.header, keys))
    token.verify_claims!(:numeric, claim_rules(provider))
    claims = token.payload
    raise Invalid, "the token has several audiences and no listed authorized party" unless authorized_party?(claims, provider.audiences)
    raise Invalid, "the token's nonce is not the one this install was given" unless nonce?(claims["nonce"], nonce_digest)
    Identity.new(provider: provider.name, subject: subject(claims["sub"]))
  rescue JWT::DecodeError, OpenSSL::PKey::PKeyError => e
    raise Invalid, e.class.name
  end

  def claim_rules(provider)
    leeway = { leeway: LEEWAY_S }
    { required: REQUIRED_CLAIMS, iss: provider.issuers, aud: provider.audiences, exp: leeway, iat: leeway, nbf: leeway }
  end

  def signing_key(header, keys)
    raise Invalid, "the token is not signed with #{ALGORITHM}" unless header["alg"] == ALGORITHM && !header.key?("crit")
    kid = header["kid"]
    raise Invalid, "the token names no key" unless kid.is_a?(String)
    keys.key(kid) || raise(Invalid, "the token names a key the provider does not list")
  end

  def authorized_party?(claims, audiences)
    audience = claims["aud"]
    !(audience.is_a?(Array) && audience.size > 1) || audiences.include?(claims["azp"])
  end

  def nonce?(nonce, nonce_digest)
    nonce.is_a?(String) && ActiveSupport::SecurityUtils.secure_compare(SignInNonce.digest(nonce), nonce_digest)
  end

  def subject(sub)
    raise Invalid, "the token's subject is not a usable id" unless sub.is_a?(String) && sub.length.between?(1, MAX_SUBJECT_LENGTH)
    sub
  end
end
