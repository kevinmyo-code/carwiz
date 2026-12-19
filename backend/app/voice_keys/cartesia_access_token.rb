class CartesiaAccessToken
  PATH = "/access-token"
  VERSION = "2026-08-14"

  Refused = Class.new(StandardError)

  def initialize(api_key, url:)
    @api_key = api_key
    @uri = URI("#{url}#{PATH}")
  end

  def mint(valid_for:)
    status, body = post({ grants: { tts: true, stt: true }, expires_in: valid_for.to_i }.to_json)
    raise Refused, "cartesia answered #{status}" unless status == 200
    token = JSON.parse(body).fetch("token")
    raise Refused, "cartesia answered with an empty token" unless token.is_a?(String) && token.present?
    token
  rescue JSON::ParserError, KeyError, TypeError
    raise Refused, "cartesia answered with no token"
  end

  private

  def post(body)
    VendorHttp.post(@uri, body, { "Authorization" => "Bearer #{@api_key}", "Cartesia-Version" => VERSION, "Content-Type" => "application/json" })
  rescue VendorHttp::Down => e
    raise Refused, "cartesia did not answer: #{e.message}"
  end
end
