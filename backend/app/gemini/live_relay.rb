require "socket"

class LiveRelay
  HANDSHAKE_S = 5
  READ_BYTES = 16_384
  NOT_ALLOWED = 1008
  GONE = 1011
  RESERVED = [ 1004, 1005, 1006, 1015 ].freeze
  Refused = Class.new(StandardError)
  BROKEN = [ Refused, IOError, SystemCallError, SocketError, OpenSSL::SSL::SSLError ].freeze

  def initialize(env, url, timing, slot)
    @env = env
    @url = url
    @timing = timing
    @slot = slot
    @lock = Monitor.new
    @early = []
    @frames_in = 0
    @frames_out = 0
    @ping_s = Rails.configuration.x.speech_socket_ping_s
    @silent_s = Rails.configuration.x.speech_socket_silent_s
  end

  def call
    @timing.measure(:upstream) { open_upstream }
    relay
    [ -1, {}, [] ]
  rescue *BROKEN => e
    @upstream_io&.close
    @timing.log(status: 502, refused: e.class.name)
    [ 502, { "content-type" => "application/json" }, [ { error: "gemini did not open the speech socket" }.to_json ] ]
  ensure
    @slot.release unless @relaying
  end

  def reclaim(reason)
    @lock.synchronize do
      @reclaimed = reason
      reason == :install_deleted ? revoked : dropped(@phone_driver)
    end
  end

  private

  def open_upstream
    uri = URI(@url)
    @upstream_io = Socket.tcp(uri.host, uri.port, connect_timeout: HANDSHAKE_S)
    @upstream_io = tls(@upstream_io, uri.host) if uri.scheme == "wss"
    @upstream_driver = WebSocket::Driver.client(SocketEnd.new(io: @upstream_io, url: @url))
    @upstream_driver.on(:open) { @opened = true }
    @upstream_driver.on(:message) { |event| to_phone(event.data) }
    @upstream_driver.on(:close) { |event| upstream_closed(event) }
    @upstream_driver.start
    await_open
  end

  def tls(tcp, host)
    context = OpenSSL::SSL::SSLContext.new
    context.set_params(verify_mode: OpenSSL::SSL::VERIFY_PEER)
    socket = OpenSSL::SSL::SSLSocket.new(tcp, context)
    socket.hostname = host
    socket.sync_close = true
    socket.connect
  end

  def await_open
    deadline = clock + HANDSHAKE_S
    until @opened
      raise Refused, "gemini refused the socket" if @refused
      data = @upstream_io.read_nonblock(READ_BYTES, exception: false)
      case data
      when nil then raise Refused, "gemini closed the socket during the handshake"
      when :wait_readable, :wait_writable
        raise Refused, "gemini did not answer the handshake" unless IO.select([ @upstream_io ], nil, nil, [ deadline - clock, 0 ].max)
      else @upstream_driver.parse(data)
      end
    end
  end

  def relay
    @phone_io = @env["rack.hijack"].call
    @phone_driver = WebSocket::Driver.rack(HijackedEnd.new(io: @phone_io, env: @env))
    @phone_driver.on(:message) { |event| from_phone(event.data) }
    @phone_driver.on(:close) { |event| phone_closed(event) }
    @phone_driver.on(:pong) { @answered_at = clock }
    @answered_at = clock
    @lock.synchronize do
      @phone_driver.start
      @early.each { forward(@phone_driver, it) }
    end
    Thread.new { pump(@phone_io, @phone_driver) }
    Thread.new { pump(@upstream_io, @upstream_driver) }
    Thread.new { keep_alive }
    @relaying = true
    @slot.hold(self)
  end

  def pump(io, driver)
    loop do
      data = io.readpartial(READ_BYTES)
      @lock.synchronize { driver.parse(data) }
    end
  rescue *BROKEN
    @lock.synchronize { dropped(driver) }
  end

  def dropped(driver)
    return if @finished
    peer = driver.equal?(@phone_driver) ? @upstream_driver : @phone_driver
    peer.close("the other end dropped", GONE)
  rescue *BROKEN
    nil
  ensure
    finish(GONE)
  end

  def revoked
    return if @finished
    [ @phone_driver, @upstream_driver ].each { it.close("install deleted", NOT_ALLOWED) }
  rescue *BROKEN
    nil
  ensure
    finish(NOT_ALLOWED)
  end

  def keep_alive
    until @finished
      sleep @ping_s
      @lock.synchronize do
        next if @finished
        next reclaim(:phone_silent) if clock - @answered_at > @silent_s
        @phone_driver.ping
      end
    end
  end

  def from_phone(data)
    @frames_in += 1
    return refuse_model if @frames_in == 1 && !(data.is_a?(String) && GeminiAllowlist.live_setup?(data))
    forward(@upstream_driver, data)
  end

  def to_phone(data)
    @frames_out += 1
    @timing.mark(:first_message)
    @phone_driver ? forward(@phone_driver, data) : @early << data
  end

  def refuse_model
    @phone_driver.close("model not allowed", NOT_ALLOWED)
    finish(NOT_ALLOWED)
  end

  def phone_closed(event)
    @upstream_driver.close(event.reason, sendable(event.code))
    finish(event.code)
  end

  def upstream_closed(event)
    return @refused = true unless @phone_driver
    @phone_driver.close(event.reason, sendable(event.code))
    finish(event.code)
  end

  def finish(code)
    return if @finished
    @finished = true
    [ @phone_io, @upstream_io ].compact.reject(&:closed?).each(&:close)
    @slot.release
    @timing.log(close: code, frames_in: @frames_in, frames_out: @frames_out, **{ reclaimed: @reclaimed }.compact)
  end

  def forward(driver, data) = data.is_a?(Array) ? driver.binary(data) : driver.text(data)

  def sendable(code) = code.nil? || RESERVED.include?(code) ? GONE : code

  def clock = Process.clock_gettime(Process::CLOCK_MONOTONIC)
end
