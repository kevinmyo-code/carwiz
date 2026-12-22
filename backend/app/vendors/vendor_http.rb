module VendorHttp
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 10
  NEVER_CONNECTED = [ Net::OpenTimeout, SocketError, Errno::ECONNREFUSED, Errno::EHOSTUNREACH, Errno::ENETUNREACH ].freeze
  UPSTREAM_DOWN = [ EOFError, IOError, OpenSSL::SSL::SSLError, Net::OpenTimeout, Net::ReadTimeout, SocketError, SystemCallError, Zlib::Error ].freeze

  Down = Class.new(StandardError)
  Reply = Data.define(:status, :body, :cache_control)

  def self.post(uri, body, headers, open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S)
    call(uri, open_timeout_s:, read_timeout_s:) { it.post(uri.path, body, headers) }
  end

  def self.get(uri, headers) = call(uri) { it.get(uri.request_uri, headers) }

  def self.get_reply(uri, headers)
    response = start(uri) { it.get(uri.request_uri, headers) }
    Reply.new(status: response.code.to_i, body: response.body, cache_control: response["cache-control"])
  end

  def self.call(uri, **timeouts, &)
    response = start(uri, **timeouts, &)
    [ response.code.to_i, response.body ]
  end

  def self.start(uri, open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S)
    Net::HTTP.start(uri.host, uri.port, use_ssl: uri.scheme == "https", open_timeout: open_timeout_s, read_timeout: read_timeout_s) { yield it }
  rescue *UPSTREAM_DOWN, Net::HTTPBadResponse => e
    raise Down, e.class.name
  end
end
