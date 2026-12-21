class PlayIntegrity
  PACKAGE = "com.kevinmyo.otto"
  SCOPE = "https://www.googleapis.com/auth/playintegrity"
  UNDECIDED = {
    GoogleApi::Refused => "google_refused",
    GoogleApi::Busy => "google_busy",
    GoogleApi::Unreachable => "google_unreachable"
  }.freeze

  def self.configured(config = Rails.configuration.x)
    account = config.play_integrity_account
    account && new(GoogleAccessToken.new(account, scope: SCOPE, url: config.google_oauth_url), url: config.play_integrity_url)
  end

  def initialize(access_token, url:)
    @access_token = access_token
    @uri = URI("#{url}/v1/#{PACKAGE}:decodeIntegrityToken")
  end

  def judge(proof, nonce:)
    PlayIntegrityPayload.new(decode(proof.token)).verdict(nonce)
  rescue GoogleApi::Malformed
    AppCheckVerdict.judged([ "token_unreadable" ])
  rescue *UNDECIDED.keys => e
    AppCheckVerdict.undecided(UNDECIDED.fetch(e.class))
  end

  private

  def decode(token)
    headers = { "Authorization" => "Bearer #{@access_token.fetch}", "Content-Type" => "application/json" }
    payload = GoogleApi.post(:decode, @uri, { integrity_token: token }.to_json, headers)["tokenPayloadExternal"]
    raise GoogleApi::Unreachable, "google answered with no payload" unless payload.is_a?(Hash)
    payload
  end
end
