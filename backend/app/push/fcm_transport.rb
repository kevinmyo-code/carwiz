require "net/http"

class FcmTransport
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 15

  def post(url, headers, body)
    uri = URI(url)
    request = Net::HTTP::Post.new(uri, headers)
    request.body = body
    response = Net::HTTP.start(uri.host, uri.port, use_ssl: uri.scheme == "https", open_timeout: OPEN_TIMEOUT_S, read_timeout: READ_TIMEOUT_S, max_retries: 0) { it.request(request) }
    [ response.code.to_i, response.body.to_s ]
  rescue IOError, SystemCallError, Timeout::Error, OpenSSL::SSL::SSLError, SocketError, Net::HTTPBadResponse => error
    raise FcmSender::Unavailable, "#{uri.host} did not answer: #{error.class}"
  end
end
