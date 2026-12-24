require "socket"

class FakeAnthropic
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

  attr_reader :requests

  def initialize
    @server = TCPServer.new("127.0.0.1", 0)
    @requests = Thread::Queue.new
    @replies = Thread::Queue.new
    @clients = []
    @threads = [ Thread.new { accept } ]
  end

  def url = "http://127.0.0.1:#{@server.addr[1]}"

  def reply(&script) = @replies << script

  def connections = @clients.size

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
      request = parse(io, head)
      @requests << request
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
end
