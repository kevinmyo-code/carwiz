class GeminiRelay
  BODY_BYTES = 20_000_000
  UPSTREAM_DOWN = [ *GeminiUpstream::STALE, Net::OpenTimeout, Net::ReadTimeout, SocketError, SystemCallError ].freeze

  def self.call(env) = new(env).answer

  def initialize(env)
    @env = env
    @request = ActionDispatch::Request.new(env)
    @leg = route
    @timing = RelayTiming.new(@leg || :unknown)
  end

  def answer
    return reply(:not_found, error: "not a relayed Gemini call") unless @leg
    refusal = @timing.measure(:admit) { ActiveRecord::Base.with_connection { admit } }
    return reply(refusal.status, refusal.body) if refusal
    forward
  end

  private

  def route
    path = @request.path_info
    if @request.head? && [ "", "/" ].include?(path) then :warm_up
    elsif @request.post? && @request.query_string == "alt=sse" then GeminiAllowlist.stream_leg(path)
    elsif @request.get? && path == GeminiAllowlist::LIVE_PATH && WebSocket::Driver.websocket?(@env) then :live
    end
  end

  def admit
    token = ActionController::HttpAuthentication::Token.token_and_options(@request)&.first
    install = token && Install.authenticate(token)
    return RelayAdmission::Refusal.new(:unauthorized, { error: "missing or unknown install token" }) unless install
    RelayAdmission.new(install, @request.headers["X-Otto-Turn"]).refusal(@leg)
  end

  def forward
    case @leg
    when :warm_up then warm_up
    when :live then LiveRelay.new(@env, GeminiUpstream.shared.live_url, @timing).call
    else stream
    end
  rescue *UPSTREAM_DOWN => e
    @timing.log(status: 504, failed: e.class.name)
    reply(:gateway_timeout, error: "gemini did not answer")
  end

  def warm_up
    GeminiUpstream.shared.warm_up
    @timing.log(status: 204)
    [ 204, timing_header, [] ]
  end

  def stream
    upstream = GeminiUpstream.shared.stream("#{@request.path_info}?#{@request.query_string}", @request.body.read, @timing)
    [ upstream.status, { "content-type" => upstream.content_type, "cache-control" => "no-store", **timing_header }, upstream ]
  end

  def timing_header = { "server-timing" => @timing.server_timing }

  def reply(status, body)
    code = Rack::Utils.status_code(status)
    @timing.log(status: code)
    [ code, { "content-type" => "application/json", **timing_header }, [ body.to_json ] ]
  end
end
