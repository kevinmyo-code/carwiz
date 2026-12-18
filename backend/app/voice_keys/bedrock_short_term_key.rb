class BedrockShortTermKey
  HOST = "bedrock.amazonaws.com"
  SERVICE = "bedrock"
  PREFIX = "bedrock-api-key-"
  VERSION = "&Version=1"
  EMPTY_BODY_SHA256 = OpenSSL::Digest::SHA256.hexdigest("")

  def initialize(access_key_id:, secret_access_key:, region:)
    @region = region
    @signer = Aws::Sigv4::Signer.new(service: SERVICE, region:, access_key_id:, secret_access_key:)
  end

  def mint(valid_for:, at: Time.now)
    url = @signer.presign_url(
      http_method: "POST",
      url: "https://#{HOST}/?Action=CallWithBearerToken",
      expires_in: valid_for.to_i,
      body_digest: EMPTY_BODY_SHA256,
      time: at
    )
    PREFIX + Base64.strict_encode64(url.to_s.delete_prefix("https://") + VERSION)
  end
end
