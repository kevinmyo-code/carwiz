HijackedEnd = Data.define(:io, :env) do
  def write(data) = io.write(data)
end
