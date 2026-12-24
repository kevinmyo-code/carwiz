class ConsultDeadline < Data.define(:ends_at)
  SHORTEST_READ_S = 0.1

  def self.after(seconds) = new(ends_at: now + seconds)

  def self.now = Process.clock_gettime(Process::CLOCK_MONOTONIC)

  def left_s = ends_at - self.class.now

  def read_timeout_s(longest) = left_s.clamp(SHORTEST_READ_S, longest)
end
