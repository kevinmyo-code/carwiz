class UpstreamStream
  def initialize(http, request, upstream, timing)
    @http = http
    @upstream = upstream
    @timing = timing
    @bytes = 0
    @complete = false
    @chunks = Enumerator.new do |out|
      http.request(request) do |response|
        out << response
        response.read_body { out << it }
      end
    end
    @response = @chunks.next
  end

  def status = @response.code.to_i

  def content_type = @response["content-type"] || "application/json"

  def each
    loop do
      chunk = @chunks.next
      @timing.mark(:first_byte)
      @bytes += chunk.bytesize
      yield chunk
    end
    @complete = true
  end

  def close(**facts)
    @upstream.release(@http, @complete)
    @timing.log(status:, bytes: @bytes, complete: @complete, **facts)
  end
end
