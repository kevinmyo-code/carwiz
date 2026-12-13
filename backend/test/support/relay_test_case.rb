require "net/http"
require "puma/server"

class RelayTestCase < ActiveSupport::TestCase
  TEXT_MODEL = "gemini-3.5-flash-lite"
  SPEECH_MODEL = "gemini-3.8-flash-tts"
  LIVE = "/gemini#{GeminiAllowlist::LIVE_PATH}".freeze
  CLIENT_WAIT_S = 10

  self.lock_threads = true

  setup do
    @gemini = FakeGemini.new
    GeminiUpstream.shared = GeminiUpstream.new(rest: @gemini.url, live: @gemini.url("ws"), key: "test-gemini-key")
    @puma_log = StringIO.new
    @backend = Puma::Server.new(Rails.application, nil, { min_threads: 1, max_threads: 8, log_writer: Puma::LogWriter.new(@puma_log, @puma_log) })
    @backend.add_tcp_listener("127.0.0.1", 0)
    @backend.run
  end

  teardown do
    @gemini&.stop
    @backend&.stop(true)
    $stderr.write(@puma_log.string) if @puma_log
    GeminiUpstream.shared = nil
  end

  def backend_url(path) = "http://127.0.0.1:#{@backend.connected_ports.first}#{path}"

  def register
    JSON.parse(Net::HTTP.post(URI(backend_url("/installs")), "").body).fetch("token")
  end

  def use_up_today(token)
    install = Install.authenticate(token)
    Rails.configuration.x.daily_turn_limit.times { install.usage_turns.create!(turn_id: "used-#{it}", day: Date.current) }
  end

  def stream_path(model) = "/gemini/v1beta/models/#{model}:streamGenerateContent?alt=sse"

  def headers(token, turn: "call-1")
    { "Authorization" => "Bearer #{token}", "X-Otto-Turn" => turn, "Content-Type" => "application/json" }.compact
  end

  def relay(request_class, path, headers, body = nil)
    uri = URI(backend_url(path))
    request = request_class.new(uri, headers)
    request.body = body
    Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S) { it.request(request) }
  end

  def stream(path, headers, body)
    chunks = Thread::Queue.new
    Thread.new do
      uri = URI(backend_url(path))
      request = Net::HTTP::Post.new(uri, headers)
      request.body = body
      Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S) do |http|
        http.request(request) do |response|
          chunks << response
          response.read_body { chunks << it }
        end
      end
      chunks << :done
    rescue StandardError => e
      chunks << e
    end
    chunks
  end

  def upgrade_headers(token)
    {
      "Authorization" => token && "Bearer #{token}",
      "Connection" => "Upgrade",
      "Upgrade" => "websocket",
      "Sec-WebSocket-Version" => "13",
      "Sec-WebSocket-Key" => "dGhlIHNhbXBsZSBub25jZQ=="
    }.compact
  end

  def capture_log
    io = StringIO.new
    logger = ActiveSupport::TaggedLogging.logger(io)
    Rails.logger.broadcast_to(logger)
    yield io
    io.string
  ensure
    Rails.logger.stop_broadcasting_to(logger)
  end

  def eventually(seconds = 5)
    deadline = Process.clock_gettime(Process::CLOCK_MONOTONIC) + seconds
    sleep 0.02 until yield || Process.clock_gettime(Process::CLOCK_MONOTONIC) > deadline
    yield
  end
end
