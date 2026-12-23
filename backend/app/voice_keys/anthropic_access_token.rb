class AnthropicAccessToken
  PATH = "/v1/oauth/token"
  GRANT_TYPE = "urn:ietf:params:oauth:grant-type:jwt-bearer"
  ALGORITHM = "ES256"
  CLAIMS = { iss: "https://otto.kevinwin.dev", sub: "otto-phone", aud: "https://api.anthropic.com" }.freeze
  TIMEOUTS = { open_timeout_s: 1, read_timeout_s: 2 }.freeze
  MAY_END_EARLY_BY = 1.minute
  TOKEN = /\A[!-~]+\z/
  ERROR_WORD = /\A[a-z_]{1,60}\z/

  Refused = Class.new(StandardError)

  def initialize(sign_in, url:)
    @sign_in = sign_in
    @uri = URI("#{url}#{PATH}")
  end

  def mint(valid_for:)
    status, body = post(exchange(valid_for).to_json)
    answer = fields(body)
    raise Refused, [ "anthropic answered #{status}", error_word(answer) ].compact.join(" ") unless status == 200
    token, lasts = answer.values_at("access_token", "expires_in")
    raise Refused, "anthropic answered with no token" unless TOKEN === token
    raise Refused, "anthropic answered with a token that ends too soon" unless lasts.is_a?(Numeric) && lasts >= valid_for - MAY_END_EARLY_BY
    token
  end

  private

  def post(body)
    Timeout.timeout(TIMEOUTS.values.sum) { VendorHttp.post(@uri, body, { "Content-Type" => "application/json" }, **TIMEOUTS) }
  rescue VendorHttp::Down, Timeout::Error => e
    raise Refused, "anthropic did not answer: #{e.message}"
  end

  def exchange(valid_for)
    { grant_type: GRANT_TYPE, assertion: assertion(valid_for, Time.current), federation_rule_id: @sign_in.federation_rule_id, organization_id: @sign_in.organization_id }
  end

  def assertion(valid_for, now)
    claims = { **CLAIMS, iat: now.to_i, exp: (now + valid_for).to_i, jti: SecureRandom.uuid }
    JWT.encode(claims, @sign_in.private_key, ALGORITHM, { kid: key_id })
  end

  def key_id = JWT::JWK.new(@sign_in.private_key, nil, kid_generator: JWT::JWK::Thumbprint).kid

  def fields(body)
    parsed = JSON.parse(body.to_s)
    parsed.is_a?(Hash) ? parsed : {}
  rescue JSON::ParserError
    {}
  end

  def error_word(answer)
    error = answer["error"]
    word = error["type"] if error.is_a?(Hash)
    word if ERROR_WORD === word
  end
end
