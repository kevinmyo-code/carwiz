class GeminiLiveToken
  PATH = "/v1beta/auth_tokens"
  MODEL = "models/gemini-transcribe-live-1"

  Refused = Class.new(StandardError)

  def initialize(api_key, url:)
    @api_key = api_key
    @uri = URI("#{url}#{PATH}")
  end

  def mint(valid_for:, at: Time.now)
    expires = (at + valid_for).utc.iso8601
    status, body = post({ uses: 0, expireTime: expires, newSessionExpireTime: expires, bidiGenerateContentSetup: { model: MODEL }, fieldMask: "model" }.to_json)
    raise Refused, "gemini auth tokens answered #{status}" unless status == 200
    token = JSON.parse(body).fetch("name")
    raise Refused, "gemini auth tokens answered with an empty token" unless token.is_a?(String) && token.present?
    token
  rescue JSON::ParserError, KeyError, TypeError
    raise Refused, "gemini auth tokens answered with no token"
  end

  private

  def post(body)
    VendorPost.call(@uri, body, { "x-goog-api-key" => @api_key, "Content-Type" => "application/json" })
  rescue VendorPost::Down => e
    raise Refused, "gemini did not answer: #{e.message}"
  end
end
