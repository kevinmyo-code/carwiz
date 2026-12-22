class FcmSender
  Unavailable = Class.new(StandardError)

  SEND_PATH = "/v1/projects/%s/messages:send"
  SCOPE = "https://www.googleapis.com/auth/firebase.messaging"
  TOKEN_REUSED_FOR = 50.minutes
  GONE_ERRORS = %w[UNREGISTERED INVALID_ARGUMENT].freeze

  def initialize(account, oauth_url:, fcm_url:, clock: -> { Time.current })
    @account = account
    @tokens = GoogleAccessToken.new(account.service, scope: SCOPE, url: oauth_url)
    @fcm_url = fcm_url
    @clock = clock
    @access = nil
  end

  def deliver(token, message)
    status, body = post({ message: message.merge(token:) }.to_json)
    return :sent if status == 200
    return :token_gone if [ 400, 404 ].include?(status) && GONE_ERRORS.include?(fcm_error(body))
    raise Unavailable, "FCM answered #{status} #{fcm_error(body)}"
  end

  private

  def post(body)
    VendorHttp.post(URI(@fcm_url + format(SEND_PATH, @account.project_id)), body, { "Authorization" => "Bearer #{access_token}", "Content-Type" => "application/json" })
  rescue VendorHttp::Down => error
    raise Unavailable, "FCM did not answer: #{error.message}"
  end

  def access_token
    now = @clock.call
    @access = { token: fetch_token(now), renew_at: now + TOKEN_REUSED_FOR } if @access.nil? || now >= @access.fetch(:renew_at)
    @access.fetch(:token)
  end

  def fetch_token(now)
    @tokens.fetch(at: now)
  rescue GoogleApi::Failure => error
    raise Unavailable, "Google sign-in failed: #{error.message}"
  end

  def fcm_error(body)
    error = JSON.parse(body.to_s)["error"]
    Array(error["details"]).filter_map { it["errorCode"] }.first || error["status"]
  rescue JSON::ParserError, TypeError, NoMethodError
    nil
  end
end
