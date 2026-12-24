class ConsultRun
  AT_ONCE = 5
  ROOM = Concurrent::Semaphore.new(AT_ONCE)
  ANSWER_WITHIN_S = 36
  ANSWER_WITH_TALK_WITHIN_S = 52

  Full = Class.new(StandardError)

  FAILED = [ Full, OpusConsult::NoAnswer, NeonConsult::NoAnswer, *VendorHttp::UPSTREAM_DOWN ].freeze
  NOT_BILLED = [ Full, OpusConsult::Refused, NeonConsult::Refused, *VendorHttp::NEVER_CONNECTED ].freeze

  def self.answer(ask) = ROOM.try_acquire { new(ask).answer } || raise(Full)

  def self.billed?(failure) = NOT_BILLED.none? { it === failure }

  def initialize(ask, within_s: ask.talk ? ANSWER_WITH_TALK_WITHIN_S : ANSWER_WITHIN_S)
    @ask = ask
    @deadline = ConsultDeadline.after(within_s)
  end

  def answer
    opus = OpusConsult.configured
    return fall_back("opus_unconfigured") unless opus
    opus.answer(@ask, @deadline)
  rescue OpusConsult::Refused
    raise unless time_to_read.positive?
    fall_back("opus_refused")
  end

  private

  def fall_back(why)
    Rails.logger.info("consult_fallback model=#{NeonConsult::MODEL} why=#{why}")
    text = NeonConsult.new.answer(@ask.prompt, read_timeout_s: [ time_to_read, GeminiUpstream::READ_TIMEOUT_S ].min)
    ConsultAnswer.new(text:, sources: [])
  end

  def time_to_read = @deadline.left_s - GeminiUpstream::OPEN_TIMEOUT_S
end
