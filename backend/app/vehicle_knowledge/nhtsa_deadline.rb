class NhtsaDeadline
  def self.after(budget_s) = new(budget_s, Process.clock_gettime(Process::CLOCK_MONOTONIC) + budget_s)

  def initialize(budget_s, ends_at)
    @budget_s = budget_s
    @ends_at = ends_at
  end

  def left_s(path)
    left = @ends_at - Process.clock_gettime(Process::CLOCK_MONOTONIC)
    raise NhtsaApi::Unavailable, "NHTSA #{path} was not asked: the lookup used its #{@budget_s} s" unless left.positive?
    left
  end
end
