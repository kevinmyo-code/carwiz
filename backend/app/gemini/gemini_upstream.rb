require "net/http"

class GeminiUpstream
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 30
  KEEP_ALIVE_S = 30
  SPARES = 1
  STALE = [ EOFError, IOError, Errno::ECONNRESET, Errno::EPIPE, OpenSSL::SSL::SSLError ].freeze

  class << self
    attr_writer :shared

    def shared = @shared ||= from_config

    def from_config
      config = Rails.configuration.x
      key = config.gemini_api_key.presence || raise(KeyError, "GEMINI_API_KEY is not set, so the Gemini relay cannot run")
      new(rest: config.gemini_rest_url, live: config.gemini_live_url, key:)
    end
  end

  def initialize(rest:, live:, key:)
    @rest = URI(rest)
    @live = live
    @key = key
    @idle = Thread::Queue.new
    @opening = 0
    @lock = Mutex.new
  end

  def live_url = "#{@live}#{GeminiAllowlist::LIVE_PATH}?#{URI.encode_www_form(key: @key)}"

  def warm_up
    attempt do |http|
      http.head("/")
      release(http, true)
    end
  end

  def stream(path, body, timing)
    attempt(timing) { |http| timing.measure(:upstream) { UpstreamStream.new(http, post(path, body), self, timing) } }
  end

  def release(http, reusable)
    if reusable && http.started?
      @idle << http
    else
      http.finish if http.started?
      keep_spare
    end
  end

  private

  def attempt(timing = nil)
    reused, http = session(timing)
    yield http
  rescue *STALE
    release(http, false)
    raise unless reused
    fresh = start
    begin
      yield fresh
    rescue StandardError
      release(fresh, false)
      raise
    end
  rescue StandardError
    release(http, false) if http
    raise
  end

  def session(timing)
    http = @idle.pop(true)
    keep_spare
    [ true, http ]
  rescue ThreadError
    keep_spare
    [ false, timing ? timing.measure(:connect) { start } : start ]
  end

  def keep_spare
    @lock.synchronize do
      return if @idle.size + @opening >= SPARES
      @opening += 1
    end
    Thread.new { open_spare }
  end

  def open_spare
    @idle << start
  rescue StandardError => e
    Rails.logger.warn("gemini_upstream spare_failed=#{e.class.name}")
  ensure
    @lock.synchronize { @opening -= 1 }
  end

  def start
    http = Net::HTTP.new(@rest.host, @rest.port)
    http.use_ssl = @rest.scheme == "https"
    http.open_timeout = OPEN_TIMEOUT_S
    http.read_timeout = READ_TIMEOUT_S
    http.keep_alive_timeout = KEEP_ALIVE_S
    http.start
  end

  def post(path, body)
    request = Net::HTTP::Post.new(path)
    request["content-type"] = "application/json"
    request["accept-encoding"] = "identity"
    request["x-goog-api-key"] = @key
    request.body = body
    request
  end
end
