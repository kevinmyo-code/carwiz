require "test_helper"

class BodySizeTest < ServerTestCase
  test "an upload over the cap gets a 413 that its sender can read" do
    answer = send_request(Net::HTTP::Post, "/call_transcripts", { "Content-Type" => "application/json" }, "x" * (RequestBodyLimit::BODY_BYTES + 1))

    assert_equal "413", answer.code
  end

  test "an upload far over the cap is cut off before the server has read it all" do
    [ [ "Content-Length: 200000000" ], [ "Transfer-Encoding: chunked" ] ].each do |(length)|
      assert_operator megabytes_taken("POST /installs HTTP/1.1\r\nHost: x\r\n#{length}\r\n\r\n"), :<, 50, length
    end
  end

  def megabytes_taken(head)
    socket = TCPSocket.new("127.0.0.1", @backend.connected_ports.first)
    socket.write(head)
    200.times do |sent|
      socket.write("f4240\r\n#{"x" * 1_000_000}\r\n")
    rescue Errno::ECONNRESET, Errno::EPIPE
      return sent
    end
    200
  ensure
    socket.close
  end
end
