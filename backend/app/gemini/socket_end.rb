class SocketEnd
  attr_reader :url, :env

  def initialize(io, url: nil, env: nil)
    @io = io
    @url = url
    @env = env
  end

  def write(data) = @io.write(data)
end
