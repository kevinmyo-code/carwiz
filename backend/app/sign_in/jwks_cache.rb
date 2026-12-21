class JwksCache
  KEEP_AT_LEAST = 5.minutes
  KEEP_AT_MOST = 24.hours
  REFETCH_GAP = 1.minute
  MAX_AGE = /(?:\A|[\s,])max-age=(\d+)/i

  Unavailable = Class.new(StandardError)

  CACHES = {}
  CACHES_LOCK = Mutex.new

  def self.for(provider) = CACHES_LOCK.synchronize { CACHES[provider.jwks_url] ||= new(provider.jwks_url) }

  def initialize(url)
    @uri = URI(url)
    @lock = Mutex.new
    @keys = {}
    @expires_at = nil
    @fetched_at = nil
  end

  def key(kid)
    @lock.synchronize do
      now = Time.current
      refresh(now) unless @expires_at&.after?(now)
      return @keys[kid] if @keys.key?(kid) || !may_fetch?(now)
      refresh(now)
      @keys[kid]
    end
  end

  private

  def may_fetch?(now) = @fetched_at.nil? || @fetched_at <= now - REFETCH_GAP

  def refresh(now)
    raise Unavailable, "the keys were fetched less than a minute ago and failed" unless may_fetch?(now)
    @fetched_at = now
    reply = VendorHttp.get_reply(@uri, { "Accept" => "application/json" })
    raise Unavailable, "the key server answered #{reply.status}" unless reply.status == 200
    @keys = signing_keys(reply.body)
    @expires_at = now + kept_for(reply.cache_control)
  rescue VendorHttp::Down => e
    raise Unavailable, "the key server did not answer: #{e.message}"
  end

  def signing_keys(body)
    keys = JSON.parse(body).fetch("keys").filter_map { signing_key(it) }.to_h
    raise Unavailable, "the key server listed no RS256 signing key" if keys.empty?
    keys
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError, JWT::JWKError, OpenSSL::PKey::PKeyError
    raise Unavailable, "the key server answered with keys that are not readable"
  end

  def signing_key(jwk)
    usable = jwk["kty"] == "RSA" && jwk["kid"].is_a?(String) && jwk.fetch("use", "sig") == "sig" && jwk.fetch("alg", IdentityToken::ALGORITHM) == IdentityToken::ALGORITHM
    [ jwk["kid"], JWT::JWK.import(jwk.slice("kty", "n", "e")).verify_key ] if usable
  end

  def kept_for(cache_control)
    seconds = cache_control.to_s[MAX_AGE, 1].to_i
    seconds.clamp(KEEP_AT_LEAST.to_i, KEEP_AT_MOST.to_i).seconds
  end
end
