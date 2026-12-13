require "test_helper"
require "socket"

class RequestLogPrivacyTest < RelayTestCase
  IPV4 = "198.51.100.23".freeze
  IPV6 = "2001:db8::23".freeze

  Puma::Configuration.new(config_files: [ Rails.root.join("config/puma.rb").to_s ]).load

  def get(path, headers)
    relay(Net::HTTP::Get, path, headers)
  end

  def logged
    rails = capture_log { yield }
    rails + @puma_log.string
  end

  test "a request line keeps the method, path, and request id and drops an IPv4 client address" do
    response = nil
    log = logged { response = get("/install", "X-Forwarded-For" => IPV4) }

    assert_includes log, %(Started GET "/install")
    assert_includes log, "[#{response["x-request-id"]}]"
    refute_includes log, IPV4
  end

  test "a request line drops an IPv6 client address" do
    log = logged { get("/install", "X-Forwarded-For" => IPV6) }

    assert_includes log, %(Started GET "/install")
    refute_includes log, IPV6
  end

  test "conflicting client address headers reach no log line" do
    log = logged { get("/install", "X-Forwarded-For" => IPV4, "Client-IP" => IPV6) }

    assert_includes log, %(Started GET "/install")
    refute_includes log, IPV4
    refute_includes log, IPV6
  end

  test "the speech socket's request line drops the client address" do
    phone = nil
    log = logged do
      phone = PhoneSocket.new(backend_url(LIVE).sub("http", "ws"), "Authorization" => "Bearer #{register}", "X-Forwarded-For" => IPV4)
      assert phone.opened?
    end

    assert_includes log, %(Started GET "#{LIVE}")
    refute_includes log, IPV4
  ensure
    phone&.hang_up
  end

  test "Puma's error line for a malformed request drops the client address" do
    port = @backend.connected_ports.first
    socket = TCPSocket.new("127.0.0.1", port)
    socket.write("GET /install HTTP/1.1\r\nHost: x\r\nX-Forwarded-For: #{IPV4}\r\nnot a header\r\n\r\n")
    socket.read

    assert eventually { @puma_log.string.include?("/install") }
    refute_includes @puma_log.string, IPV4
  ensure
    socket&.close
  end
end
