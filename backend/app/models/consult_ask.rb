class ConsultAsk < Data.define(:why, :question, :car, :codes, :facts, :talk)
  WHY = %w[user_asked offer_after_codes offer_after_pushback offer_after_hard_case].freeze
  CODE = /\A[PCBU][0-9A-F]{4}\z/
  MOST_CODES = 50
  CAR_CHARACTERS = 100
  QUESTION_CHARACTERS = 1_000
  FACTS_CHARACTERS = 20_000
  INSTRUCTION = "You are a master automotive technician advising a car owner through a voice assistant. " \
    "You get the car's facts as read from its OBD2 port. Reason over all of them together. " \
    "Answer in at most five short spoken sentences: the most likely cause, how sure you are, " \
    "what to check first and what it costs roughly, and whether it is safe to keep driving. " \
    "No lists, no markdown."

  def self.parse(body)
    raise ActionController::BadRequest, "the consult is not a JSON object" unless body.is_a?(Hash)
    ask = new(**body.slice(*members.map(&:to_s)).symbolize_keys.reverse_merge(members.index_with(nil)))
    problem = ask.problem
    raise ActionController::BadRequest, problem if problem
    ask.talk.nil? ? ask : ask.with(talk: ConsultTalk.parse(ask.talk))
  end

  def initialize(talk: nil, **) = super

  def problem
    return "why is not one of #{WHY.join(", ")}" unless WHY.include?(why)
    return "car is missing or longer than #{CAR_CHARACTERS} characters" unless text?(car, 1..CAR_CHARACTERS)
    return "question is longer than #{QUESTION_CHARACTERS} characters" unless text?(question, 0..QUESTION_CHARACTERS)
    return "facts are missing or longer than #{FACTS_CHARACTERS} characters" unless text?(facts, 1..FACTS_CHARACTERS)
    return "codes is not a list of up to #{MOST_CODES} trouble codes" unless codes.is_a?(Array) && codes.size <= MOST_CODES && codes.all? { it.is_a?(String) && it.match?(CODE) }
    "the consult holds a VIN" if [ car, question, facts ].any? { VinHash.in_text?(it) }
  end

  def findings_hmac(key)
    return if codes.empty?
    OpenSSL::HMAC.hexdigest("SHA256", key, findings)
  end

  def instruction = talk ? ConsultTalk::INSTRUCTION : INSTRUCTION

  def prompt = "#{facts}\n\n#{asked}"

  def prompt_with_talk = [ facts, talk&.prompt, asked ].compact.join("\n\n")

  private

  def findings
    found = codes.uniq.sort
    talk ? [ car, found, question, talk.owner_said ].to_json : [ car, *found ].join("\n")
  end

  def asked = "Owner asks: #{question.presence || "What is wrong with my car?"}"

  def text?(value, lengths) = value.is_a?(String) && !value.include?("\0") && lengths.cover?(value.length)
end
