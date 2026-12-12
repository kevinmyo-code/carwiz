SocketEnd = Data.define(:io, :url) do
  def write(data) = io.write(data)
end
