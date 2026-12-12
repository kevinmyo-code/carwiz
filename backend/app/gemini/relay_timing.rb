class RelayTiming
  def initialize(leg)
    @leg = leg
    @started = now
    @marks = {}
  end

  def measure(step)
    from = now
    yield
  ensure
    @marks[step] = now - from
  end

  def mark(step)
    @marks[step] ||= now - @started
  end

  def server_timing
    @marks.map { |step, ms| "#{step};dur=#{ms.round(1)}" }.join(", ")
  end

  def log(**facts)
    fields = { leg: @leg, **@marks.transform_keys { "#{it}_ms" }.transform_values { it.round }, total_ms: (now - @started).round, **facts }
    Rails.logger.info("gemini_relay #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end

  private

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC, :float_millisecond)
end
