module NhtsaAtOnce
  CALLS = 4
  POOL = Concurrent::ThreadPoolExecutor.new(min_threads: 0, max_threads: CALLS)

  def self.ask(&call) = Concurrent::Promises.future_on(POOL, &call)
end
