module VendorHttp
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 10
  UPSTREAM_DOWN = [ EOFError, IOError, OpenSSL::SSL::SSLError, Net::OpenTimeout, Net::ReadTimeout, SocketError, SystemCallError ].freeze

  Down = Class.new(StandardError)

  def self.post(uri, body, headers) = call(uri) { it.post(uri.path, body, headers) }

  def self.get(uri, headers) = call(uri) { it.get(uri.request_uri, headers) }

  def self.call(uri)
    response = Net::HTTP.start(uri.host, uri.port, use_ssl: uri.scheme == "https", open_timeout: OPEN_TIMEOUT_S, read_timeout: READ_TIMEOUT_S) { yield it }
    [ response.code.to_i, response.body ]
  rescue *UPSTREAM_DOWN, Net::HTTPBadResponse => e
    raise Down, e.class.name
  end
end
