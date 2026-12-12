require "socket"

class UncorkedBody
  def initialize(body, socket)
    @body = body
    @socket = socket&.to_io
  end

  def each(&)
    @socket.setsockopt(Socket::IPPROTO_TCP, Socket::TCP_CORK, 0) if @socket && Socket.const_defined?(:TCP_CORK)
    @body.each(&)
  end

  def close = @body.close
end
