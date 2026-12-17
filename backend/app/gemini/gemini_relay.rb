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
    return reply(:not_found, { error: "not a relayed Gemini call" }) unless @leg
    refusal = @timing.measure(:admit) { ActiveRecord::Base.with_connection { admit } }
    return refused(refusal) if refusal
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
    @install = token && Install.authenticate(token)
    return unknown_install unless @install
    RelayAdmission.new(@install, @request.headers["X-Otto-Turn"], @request.headers[TurnCap::HEADER]).refusal(@leg)
  rescue Install::Gone
    unknown_install
  end

  def unknown_install = RelayAdmission::Refusal.new(:unauthorized, { error: "missing or unknown install token" })

  def forward
    case @leg
    when :warm_up then warm_up
    when :live then live
    else stream
    end
  rescue *UPSTREAM_DOWN => e
    reply(:gateway_timeout, { error: "gemini did not answer" }, failed: e.class.name)
  end

  def warm_up
    GeminiUpstream.shared.warm_up
    @timing.log(status: 204)
    [ 204, timing_header, [] ]
  end

  def live
    slot = ActiveRecord::Base.with_connection { @install.held { LiveSlots::SHARED.claim(@install.id) } }
    LiveRelay.new(@env, GeminiUpstream.shared.live_url, @timing, slot).call
  rescue Install::Gone
    refused(unknown_install)
  end

  def stream
    body = @request.body.read(BODY_BYTES + 1).to_s
    return reply(:payload_too_large, { error: "request body is larger than #{BODY_BYTES} bytes" }) if body.bytesize > BODY_BYTES
    upstream = open_upstream("#{@request.path_info}?#{@request.query_string}", body)
    [ upstream.status, { "content-type" => upstream.content_type, "cache-control" => "no-store", **timing_header }, UncorkedBody.new(upstream, @env["puma.socket"]) ]
  end

  def open_upstream(path, body)
    upstream = GeminiUpstream.shared
    @leg == :model ? upstream.hedged_stream(path, body, @timing) : upstream.stream(path, body, @timing)
  end

  def timing_header ={ "server-timing" => @timing.server_timing }

  def refused(refusal) = reply(refusal.status, refusal.body)

  def reply(status, body, **facts)
    code = Rack::Utils.status_code(status)
    @timing.log(status: code, **facts)
    [ code, { "content-type" => "application/json", **timing_header }, [ body.to_json ] ]
  end
end
