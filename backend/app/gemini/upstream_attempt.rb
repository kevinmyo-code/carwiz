class UpstreamAttempt
  attr_reader :response, :failure

  def initialize(upstream, path, body, answers)
    @chunks = Thread::Queue.new
    @thread = Thread.new { exchange(upstream, path, body, answers) }
  end

  def each_chunk
    while (chunk = @chunks.pop) != :done
      raise chunk if chunk.is_a?(Exception)
      yield chunk
    end
  end

  def stop
    @thread.kill
    @thread.join
  end

  private

  def exchange(upstream, path, body, answers)
    upstream.each_response(path, body) do |response|
      @response = response
      answers << self
      response.read_body { @chunks << it }
    end
    @chunks << :done
  rescue StandardError => e
    @response ? @chunks << e : answers << failed(e)
  end

  def failed(error)
    @failure = error
    self
  end
end
