require "net/http"
require "puma/server"

class ServerTestCase < ActiveSupport::TestCase
  include CapturedLog

  CLIENT_WAIT_S = 10
  PUMA = Puma::Configuration.new(config_files: [ Rails.root.join("config/puma.rb").to_s ]).tap(&:clamp).final_options

  self.lock_threads = true

  setup do
    @gemini = FakeGemini.new
    GeminiUpstream.shared = GeminiUpstream.new(rest: @gemini.url, key: "test-gemini-key")
    @puma_log = StringIO.new
    @backend = Puma::Server.new(Rails.application, nil, { **PUMA.slice(:http_content_length_limit), min_threads: 1, max_threads: 8, log_writer: Puma::LogWriter.new(@puma_log, @puma_log) })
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

  def send_request(request_class, path, headers, body = nil)
    uri = URI(backend_url(path))
    request = request_class.new(uri, headers)
    request.body = body
    Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S) { it.request(request) }
  end

  def eventually(seconds = 5)
    deadline = Process.clock_gettime(Process::CLOCK_MONOTONIC) + seconds
    sleep 0.02 until yield || Process.clock_gettime(Process::CLOCK_MONOTONIC) > deadline
    yield
  end
end
