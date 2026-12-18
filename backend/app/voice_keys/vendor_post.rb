module VendorPost
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 10

  Down = Class.new(StandardError)

  def self.call(uri, body, headers)
    response = Net::HTTP.start(uri.host, uri.port, use_ssl: uri.scheme == "https", open_timeout: OPEN_TIMEOUT_S, read_timeout: READ_TIMEOUT_S) do |http|
      http.post(uri.path, body, headers)
    end
    [ response.code.to_i, response.body ]
  rescue *GeminiRelay::UPSTREAM_DOWN, OpenSSL::SSL::SSLError => e
    raise Down, e.class.name
  end
end
