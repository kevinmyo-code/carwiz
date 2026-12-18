require "socket"

class FakeGemini
  Request = Data.define(:method, :target, :headers, :body)

  class Reply
    def initialize(io) = @io = io

    def head(status, type = "text/event-stream")
      @io.write("HTTP/1.1 #{status} Fake\r\ncontent-type: #{type}\r\ntransfer-encoding: chunked\r\n\r\n")
    end

    def chunk(text) = @io.write("#{text.bytesize.to_s(16)}\r\n#{text}\r\n")

    def finish = @io.write("0\r\n\r\n")

    def cut = @io.close
  end

  attr_reader :requests, :live_in, :live_closed

  def initialize
    @server = TCPServer.new("127.0.0.1", 0)
    @requests = Thread::Queue.new
    @replies = Thread::Queue.new
    @live_in = Thread::Queue.new
    @live_closed = Thread::Queue.new
    @lock = Monitor.new
    @clients = []
    @threads = [ Thread.new { accept } ]
  end

  def url(scheme = "http") = "#{scheme}://127.0.0.1:#{@server.addr[1]}"

  def reply(&script) = @replies << script

  def connections = @clients.size

  def refuse_live(status) = @live_refusal = status

  def live_send(text) = @lock.synchronize { @live.text(text) }

  def live_close(code, reason) = @lock.synchronize { @live.close(reason, code) }

  def stop
    @server.close
    @threads.each(&:kill)
    @clients.reject(&:closed?).each(&:close)
  end

  private

  def accept
    loop do
      io = @server.accept
      @clients << io
      @threads << Thread.new { serve(io) }
    end
  rescue IOError
    nil
  end

  def serve(io)
    while (head = io.gets("\r\n\r\n"))
      return live(io, head) if head.match?(/^upgrade: websocket/i)
      request = parse(io, head)
      @requests << request
      next io.write("HTTP/1.1 404 Fake\r\ncontent-length: 0\r\n\r\n") if request.method == "HEAD"
      @replies.pop.call(Reply.new(io))
    end
  rescue IOError, SystemCallError
    nil
  end

  def parse(io, head)
    line, *fields = head.split("\r\n")
    method, target = line.split(" ")
    headers = fields.to_h { it.split(": ", 2).then { |name, value| [ name.downcase, value ] } }
    Request.new(method, target, headers, io.read(headers["content-length"].to_i))
  end

  def live(io, head)
    @requests << parse(io, head)
    return io.write("HTTP/1.1 #{@live_refusal} Fake\r\ncontent-length: 0\r\n\r\n") if @live_refusal
    driver = WebSocket::Driver.server(SocketEnd.new(io:, url: nil))
    @live = driver
    driver.on(:connect) { driver.start }
    driver.on(:message) { @live_in << it.data }
    driver.on(:close) { @live_closed << it.code }
    @lock.synchronize { driver.parse(head) }
    loop do
      data = io.readpartial(16_384)
      @lock.synchronize { driver.parse(data) }
    end
  end
end
