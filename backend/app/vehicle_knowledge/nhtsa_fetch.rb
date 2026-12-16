module NhtsaFetch
  THREADS = Rails.configuration.x.nhtsa_fetch_threads
  QUEUED = 8
  POOL = Concurrent::ThreadPoolExecutor.new(min_threads: 0, max_threads: THREADS, max_queue: QUEUED, fallback_policy: :abort)

  Missed = Data.define(:reason)
  Fetching = Data.define(:reason)

  def self.await(lock_name, wait_s, &fetch)
    future = Concurrent::Promises.future_on(POOL) do
      Rails.application.executor.wrap(source: "nhtsa_fetch") { AdvisoryLock.try_hold(lock_name, &fetch) }
    end
    outcome(ActiveSupport::Dependencies.interlock.permit_concurrent_loads { future.result(wait_s) }, wait_s)
  rescue Concurrent::RejectedExecutionError
    Missed.new("#{THREADS + QUEUED} NHTSA fetches are already under way")
  end

  def self.outcome(result, wait_s)
    case result
    in nil then Fetching.new("NHTSA did not answer within #{wait_s} s; the fetch goes on and fills the cache")
    in [ true, :busy, _ ] then Fetching.new("another lookup of this car is fetching it from NHTSA")
    in [ true, value, _ ] then value
    in [ false, _, NhtsaApi::Unavailable => error ] then Missed.new(error.message)
    in [ false, _, error ] then raise error
    end
  end
  private_class_method :outcome
end
