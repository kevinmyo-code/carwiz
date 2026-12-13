require "net/http"

class NhtsaTransport
  HOST = "https://api.nhtsa.gov"
  DECODER_HOST = "https://vpic.nhtsa.dot.gov"
  CLIENT_NAME = "otto-backend"
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 20

  def get(path, query, host: HOST)
    uri = URI("#{host}/#{path}?#{URI.encode_www_form(query)}")
    request = Net::HTTP::Get.new(uri)
    request["user-agent"] = CLIENT_NAME
    request["accept"] = "application/json"
    response = Net::HTTP.start(uri.host, uri.port, use_ssl: true, open_timeout: OPEN_TIMEOUT_S, read_timeout: READ_TIMEOUT_S) do |http|
      http.request(request)
    end
    [ response.code.to_i, response.body.to_s ]
  rescue IOError, SystemCallError, Timeout::Error, OpenSSL::SSL::SSLError, SocketError, Net::HTTPBadResponse => error
    raise NhtsaApi::Unavailable, "NHTSA #{path} did not answer: #{error.class}"
  end
end
