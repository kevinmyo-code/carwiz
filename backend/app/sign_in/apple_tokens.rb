class AppleTokens
  ALGORITHM = "ES256"
  SECRET_LASTS = 5.minutes
  REVOKE_TIMEOUTS = { open_timeout_s: 2, read_timeout_s: 3 }.freeze
  OWN_KEY_REFUSED = %w[invalid_client unauthorized_client].freeze
  ERROR_WORD = /\A[a-z_]{1,60}\z/

  Refused = Class.new(StandardError)
  Unavailable = Class.new(StandardError)

  def self.configured
    settings = Rails.configuration.x
    key = settings.apple_sign_in_key
    key && new(key, client_id: settings.sign_in_providers.fetch("apple").audiences.first, url: settings.apple_id_url)
  end

  def initialize(key, client_id:, url:)
    @key = key
    @client_id = client_id
    @url = url
  end

  def exchange(code, subject:)
    raise Refused, "the sign-in holds no authorization code" if code.empty?
    answer = fields(post(:token, code:, grant_type: "authorization_code"))
    refresh_token, id_token = answer.values_at("refresh_token", "id_token")
    raise Unavailable, "apple answered with no refresh token" unless refresh_token.is_a?(String) && refresh_token.present?
    raise Refused, "the authorization code belongs to another subject" unless subject_of(id_token) == subject
    refresh_token
  rescue JWT::DecodeError
    raise Unavailable, "apple answered with no readable identity token"
  end

  def revoke(refresh_token)
    post(:revoke, token: refresh_token, token_type_hint: "refresh_token", timeouts: REVOKE_TIMEOUTS)
  end

  private

  def post(call, timeouts: {}, **form)
    body = URI.encode_www_form(client_id: @client_id, client_secret: client_secret(Time.current), **form)
    status, answer = VendorHttp.post(URI("#{@url}/auth/#{call}"), body, { "Content-Type" => "application/x-www-form-urlencoded" }, **timeouts)
    return answer if status == 200
    error = error_word(answer)
    log(call, status, error)
    raise Refused, "apple refused the token or code" if status == 400 && !OWN_KEY_REFUSED.include?(error)
    raise Unavailable, "apple answered #{status}"
  rescue VendorHttp::Down => e
    log(call, :none, e.message)
    raise Unavailable, "apple did not answer"
  end

  def client_secret(now)
    claims = { iss: @key.team_id, iat: now.to_i, exp: (now + SECRET_LASTS).to_i, aud: "https://appleid.apple.com", sub: @client_id }
    JWT.encode(claims, @key.private_key, ALGORITHM, { kid: @key.key_id })
  end

  def subject_of(id_token) = JWT::EncodedToken.new(id_token.to_s).unverified_payload["sub"]

  def fields(answer)
    parsed = JSON.parse(answer.to_s)
    parsed.is_a?(Hash) ? parsed : {}
  rescue JSON::ParserError
    {}
  end

  def error_word(answer) = fields(answer)["error"].then { it if it.is_a?(String) && it.match?(ERROR_WORD) }

  def log(call, status, error) = Rails.logger.warn("apple_id call=#{call} status=#{status} error=#{error || "unknown"}")
end
