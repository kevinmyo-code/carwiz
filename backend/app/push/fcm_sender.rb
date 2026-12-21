class FcmSender
  Unavailable = Class.new(StandardError)

  TOKEN_URL = "https://oauth2.googleapis.com/token"
  SEND_URL = "https://fcm.googleapis.com/v1/projects/%s/messages:send"
  SCOPE = "https://www.googleapis.com/auth/firebase.messaging"
  GRANT = "urn:ietf:params:oauth:grant-type:jwt-bearer"
  ASSERTION_LIFETIME = 1.hour
  RENEW_BEFORE = 5.minutes
  GONE_ERRORS = %w[UNREGISTERED INVALID_ARGUMENT].freeze

  def initialize(account, transport = FcmTransport.new, clock: -> { Time.current })
    @account = account
    @transport = transport
    @clock = clock
    @access = nil
  end

  def deliver(token, message)
    status, body = @transport.post(format(SEND_URL, @account.project_id), { "authorization" => "Bearer #{access_token}", "content-type" => "application/json" }, { message: message.merge(token:) }.to_json)
    return :sent if status == 200
    return :token_gone if [ 400, 404 ].include?(status) && GONE_ERRORS.include?(fcm_error(body))
    raise Unavailable, "FCM answered #{status} #{fcm_error(body)}"
  end

  private

  def access_token
    now = @clock.call
    @access = fetch_access(now) if @access.nil? || now >= @access.fetch(:renew_at)
    @access.fetch(:token)
  end

  def fetch_access(now)
    status, body = @transport.post(TOKEN_URL, { "content-type" => "application/x-www-form-urlencoded" }, URI.encode_www_form(grant_type: GRANT, assertion: assertion(now)))
    raise Unavailable, "Google token endpoint answered #{status}" unless status == 200
    json = JSON.parse(body)
    { token: json.fetch("access_token"), renew_at: now + Integer(json.fetch("expires_in")).seconds - RENEW_BEFORE }
  rescue JSON::ParserError, KeyError, TypeError, ArgumentError
    raise Unavailable, "Google token endpoint answered in an unknown shape"
  end

  def assertion(now)
    claims = { iss: @account.client_email, scope: SCOPE, aud: TOKEN_URL, iat: now.to_i, exp: (now + ASSERTION_LIFETIME).to_i }
    JWT.encode(claims, @account.private_key, "RS256")
  end

  def fcm_error(body)
    error = JSON.parse(body)["error"]
    Array(error["details"]).filter_map { it["errorCode"] }.first || error["status"]
  rescue JSON::ParserError, TypeError
    nil
  end
end
