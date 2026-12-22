require "socket"

class FakeVendor
  Request = Data.define(:target, :headers, :body)

  attr_reader :requests

  def initialize
    @server = TCPServer.new("127.0.0.1", 0)
    @requests = Thread::Queue.new
    @replies = Thread::Queue.new
    @thread = Thread.new { loop { serve(@server.accept) } }
  end

  def url = "http://127.0.0.1:#{@server.addr[1]}"

  def reply(status, body, headers = {}) = @replies << [ status, body, headers ]

  def close
    @thread.kill
    @server.close
  end

  private

  def serve(client)
    target = client.gets.split[1]
    headers = {}
    while (line = client.gets) && line != "\r\n"
      name, value = line.split(":", 2)
      headers[name.downcase] = value.strip
    end
    @requests << Request.new(target:, headers:, body: client.read(headers.fetch("content-length", "0").to_i))
    status, body, extra = @replies.pop
    lines = extra.map { |name, value| "#{name}: #{value}\r\n" }.join
    client.write("HTTP/1.1 #{status} Fake\r\ncontent-type: application/json\r\ncontent-length: #{body.bytesize}\r\n#{lines}connection: close\r\n\r\n#{body}")
  ensure
    client.close
  end
end
