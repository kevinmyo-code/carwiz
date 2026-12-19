class VertexAccessToken
  SCOPE = "https://www.googleapis.com/auth/cloud-platform"
  JWT_BEARER = "urn:ietf:params:oauth:grant-type:jwt-bearer"
  ASSERTION_LASTS = 5.minutes

  Refused = Class.new(StandardError)

  def initialize(minter_key, caller:, oauth_url:, iam_url:)
    @minter_key = minter_key
    @oauth_uri = URI("#{oauth_url}/token")
    @iam_uri = URI("#{iam_url}/v1/projects/-/serviceAccounts/#{caller}:generateAccessToken")
  end

  def mint(valid_for:, at: Time.now)
    status, body = post(@iam_uri, { scope: [ SCOPE ], lifetime: "#{valid_for.to_i}s" }.to_json, "Authorization" => "Bearer #{minter_token(at)}", "Content-Type" => "application/json")
    raise Refused, "google iam credentials answered #{status}" unless status == 200
    field(body, "accessToken", "google iam credentials")
  end

  private

  def minter_token(at)
    status, body = post(@oauth_uri, URI.encode_www_form(grant_type: JWT_BEARER, assertion: assertion(at)), "Content-Type" => "application/x-www-form-urlencoded")
    raise Refused, "google oauth answered #{status}" unless status == 200
    field(body, "access_token", "google oauth")
  end

  def assertion(at)
    email, key_id, key = minter
    header = { alg: "RS256", typ: "JWT", kid: key_id }
    claims = { iss: email, scope: SCOPE, aud: @oauth_uri.to_s, iat: at.to_i, exp: (at + ASSERTION_LASTS).to_i }
    signed = [ header, claims ].map { base64url(it.to_json) }.join(".")
    "#{signed}.#{base64url(key.sign(OpenSSL::Digest.new("SHA256"), signed))}"
  end

  def minter
    email, key_id, pem = JSON.parse(@minter_key).fetch_values("client_email", "private_key_id", "private_key")
    [ email, key_id, OpenSSL::PKey::RSA.new(pem) ]
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError, OpenSSL::PKey::PKeyError
    raise Refused, "GOOGLE_TOKEN_MINTER_KEY is not a service account key"
  end

  def field(body, name, vendor)
    value = JSON.parse(body).fetch(name)
    raise Refused, "#{vendor} answered with an empty token" unless value.is_a?(String) && value.present?
    value
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError
    raise Refused, "#{vendor} answered with no token"
  end

  def post(uri, body, headers)
    VendorHttp.post(uri, body, headers)
  rescue VendorHttp::Down => e
    raise Refused, "google did not answer: #{e.message}"
  end

  def base64url(bytes) = Base64.urlsafe_encode64(bytes, padding: false)
end
