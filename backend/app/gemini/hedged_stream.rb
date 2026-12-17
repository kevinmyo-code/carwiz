class HedgedStream
  AFTER_S = 0.8

  def initialize(upstream, path, body, timing, after_s: AFTER_S)
    @timing = timing
    @heads = Thread::Queue.new
    @attempts = [ UpstreamAttempt.new(upstream, path, body, @heads) ]
    @bytes = 0
    @complete = false
    @winner = timing.measure(:upstream) { first_answer(upstream, path, body, after_s) }
  end

  def status = @winner.response.code.to_i

  def content_type = @winner.response["content-type"] || "application/json"

  def hedged = @attempts.size > 1

  def each
    @winner.each_chunk do |chunk|
      @timing.mark(:first_byte)
      @bytes += chunk.bytesize
      yield chunk
    end
    @complete = true
  end

  def close(**facts)
    @attempts.each { it.stop unless it.equal?(@winner) && @complete }
    @timing.log(status:, bytes: @bytes, complete: @complete, hedged:, **facts)
  end

  private

  def first_answer(upstream, path, body, after_s)
    failures = []
    loop do
      answered = @heads.pop(timeout: hedged ? nil : after_s)
      if answered.nil?
        @timing.mark(:hedge)
        @attempts << UpstreamAttempt.new(upstream, path, body, @heads)
      elsif answered.failure
        failures << answered.failure
        raise answered.failure if failures.size == @attempts.size
      else
        return answered.tap { |winner| @attempts.each { it.stop unless it.equal?(winner) } }
      end
    end
  rescue StandardError
    @attempts.each(&:stop)
    raise
  end
end
