class GoogleAccessToken
  JWT_BEARER = "urn:ietf:params:oauth:grant-type:jwt-bearer"
  ALGORITHM = "RS256"
  ASSERTION_LASTS = 5.minutes

  def initialize(account, scope:, url:)
    @account = account
    @scope = scope
    @uri = URI("#{url}/token")
  end

  def fetch(at: Time.current)
    answer = GoogleApi.post(:token, @uri, URI.encode_www_form(grant_type: JWT_BEARER, assertion: assertion(at)), "Content-Type" => "application/x-www-form-urlencoded")
    token = answer["access_token"]
    raise GoogleApi::Unreachable, "google answered with no access token" unless token.is_a?(String) && token.present?
    token
  rescue GoogleApi::Malformed => e
    raise GoogleApi::Refused, e.message
  end

  private

  def assertion(at)
    claims = { iss: @account.client_email, scope: @scope, aud: @uri.to_s, iat: at.to_i, exp: (at + ASSERTION_LASTS).to_i }
    JWT.encode(claims, @account.private_key, ALGORITHM, { typ: "JWT", kid: @account.private_key_id })
  end
end
