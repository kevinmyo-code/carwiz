class ConsultRun
  AT_ONCE = 5
  ROOM = Concurrent::Semaphore.new(AT_ONCE)
  ANSWER_WITHIN_S = 36
  ANSWER_WITH_TALK_WITHIN_S = 52

  Full = Class.new(StandardError)

  FAILED = [ Full, OpusConsult::NoAnswer, *VendorHttp::UPSTREAM_DOWN ].freeze
  NOT_BILLED = [ Full, OpusConsult::Refused, *VendorHttp::NEVER_CONNECTED ].freeze

  def self.answer(ask) = ROOM.try_acquire { new(ask).answer } || raise(Full)

  def self.billed?(failure) = NOT_BILLED.none? { it === failure }

  def initialize(ask, within_s: ask.talk ? ANSWER_WITH_TALK_WITHIN_S : ANSWER_WITHIN_S)
    @ask = ask
    @deadline = ConsultDeadline.after(within_s)
  end

  def answer = OpusConsult.from_config.answer(@ask, @deadline)
end
