class ConsultRun
  AT_ONCE = 5
  ROOM = Concurrent::Semaphore.new(AT_ONCE)
  ANSWER_WITHIN_S = 36

  Full = Class.new(StandardError)

  FAILED = [ Full, OpusConsult::NoAnswer, NeonConsult::NoAnswer, *VendorHttp::UPSTREAM_DOWN ].freeze
  NOT_BILLED = [ Full, OpusConsult::Refused, NeonConsult::Refused, *VendorHttp::NEVER_CONNECTED ].freeze

  def self.answer(prompt) = ROOM.try_acquire { new(prompt).answer } || raise(Full)

  def self.billed?(failure) = NOT_BILLED.none? { it === failure }

  def initialize(prompt, within_s: ANSWER_WITHIN_S)
    @prompt = prompt
    @gives_up_at = now + within_s
  end

  def answer
    opus = OpusConsult.configured
    return fall_back("opus_unconfigured") unless opus
    opus.answer(@prompt)
  rescue OpusConsult::Refused
    raise unless time_to_read.positive?
    fall_back("opus_refused")
  end

  private

  def fall_back(why)
    Rails.logger.info("consult_fallback model=#{NeonConsult::MODEL} why=#{why}")
    NeonConsult.new.answer(@prompt, read_timeout_s: [ time_to_read, GeminiUpstream::READ_TIMEOUT_S ].min)
  end

  def time_to_read = @gives_up_at - now - GeminiUpstream::OPEN_TIMEOUT_S

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC)
end
