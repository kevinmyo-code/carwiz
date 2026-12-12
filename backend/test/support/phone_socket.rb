require "socket"

class PhoneSocket
  attr_reader :messages, :closes

  def initialize(url, headers)
    uri = URI(url)
    @io = TCPSocket.new(uri.host, uri.port)
    @lock = Monitor.new
    @opened = Thread::Queue.new
    @messages = Thread::Queue.new
    @closes = Thread::Queue.new
    @driver = WebSocket::Driver.client(SocketEnd.new(io: @io, url:))
    headers.each { |name, value| @driver.set_header(name, value) }
    @driver.on(:open) { @opened << true }
    @driver.on(:message) { @messages << it.data }
    @driver.on(:close) do |event|
      @closes << event.code
      @opened << false
    end
    @driver.start
    @reader = Thread.new { read }
  end

  def opened? = @opened.pop(timeout: 5) == true

  def say(text) = @lock.synchronize { @driver.text(text) }

  def go_silent = @reader.kill

  def hang_up
    @reader.kill
    @io.close unless @io.closed?
  end

  private

  def read
    loop do
      data = @io.readpartial(16_384)
      @lock.synchronize { @driver.parse(data) }
    end
  rescue IOError, SystemCallError
    @closes << :dropped
  end
end
