module CallTranscriptForm
  TURNS = 1_000
  TURN_CHARS = 20_000
  TOOLS = 200
  TOOL_CHARS = 100
  APP_VERSION_CHARS = 40
  LONGEST_MS = 1.day.in_milliseconds
  PLATFORMS = %w[android ios].freeze
  SPEAKERS = %w[user otto].freeze
  TURN_FIELDS = %w[at_ms photo text who].freeze
  LOG_LINES = 5_000
  LOG_CHARS = 500
  LOG_FIELDS = %w[at_ms line].freeze
  TOOL_ANSWERS = 200
  ANSWER_CHARS = 4_000
  TOOL_ANSWER_FIELDS = %w[answer at_ms tool].freeze
  CAR_TEXT_CHARS = 100
  CODES = 100
  CODE_CHARS = 20
  YEARS = 1886..2100
  ENGINE_LITERS = 0.0..20.0
  FUELS = %w[Gasoline Diesel Hybrid PlugInHybrid Electric FlexFuel NaturalGas Propane Hydrogen].freeze
  ZONED_TIME = /\A\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?(?:Z|[+-]\d{2}:\d{2})\z/
  LATEST_START_AHEAD = 1.day

  Invalid = Class.new(StandardError)

  RULES = {
    "call_id" => :call_id?,
    "started_at" => :started_at?,
    "length_ms" => :ms?,
    "app_version" => :app_version?,
    "platform" => :platform?,
    "tools" => :tools?,
    "turns" => :turns?,
    "log" => :log?,
    "car" => :car?,
    "tool_answers" => :tool_answers?
  }.freeze

  CAR_RULES = {
    "year" => :year?,
    "make" => :car_text?,
    "model" => :car_text?,
    "engine_liters" => :liters?,
    "fuel" => :fuel?,
    "codes" => :codes?
  }.freeze

  ABSENT = { "log" => [], "car" => nil, "tool_answers" => [] }.freeze

  PROBLEMS = {
    "started_at" => "started_at must be an ISO 8601 time with a zone, from #{CallTranscript::KEPT_FOR.inspect} ago to #{LATEST_START_AHEAD.inspect} ahead"
  }.freeze

  module_function

  def parse(body)
    body = ABSENT.merge(body)
    unknown = body.keys - RULES.keys
    raise Invalid, "the transcript has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, PROBLEMS.fetch(field) { "#{field} is missing or not valid" } unless send(rule, body[field]) }
    raise Invalid, "the transcript holds a VIN outside its turns" if outside_turns(body).any? { VinHash.in_text?(it) }
    turns = without_vins(body["turns"], "text")
    log = without_vins(body["log"], "line")
    answers = without_vins(body["tool_answers"], "answer")
    row = RULES.keys.excluding("turns", "log", "tool_answers").to_h { [ it, body[it] ] }
    row.merge("started_at" => Time.iso8601(body["started_at"]), "turns" => turns, "turns_withheld" => body["turns"].size - turns.size,
      "log" => log, "log_withheld" => body["log"].size - log.size,
      "tool_answers" => answers, "tool_answers_withheld" => body["tool_answers"].size - answers.size)
  end

  def outside_turns(body)
    car = body["car"] || {}
    [ body["call_id"], body["app_version"], *body["tools"], *body["tool_answers"].map { it["tool"] }, car["make"], car["model"], *car["codes"] ].compact
  end

  def without_vins(entries, field) = entries.reject { VinHash.in_text?(it[field]) }

  def text?(value, chars) = value.is_a?(String) && value.length <= chars && !value.include?("\0")

  def call_id?(value) = TurnId.valid?(value)

  def started_at?(value)
    value.is_a?(String) && value.match?(ZONED_TIME) && Time.iso8601(value).between?(CallTranscript::KEPT_FOR.ago, LATEST_START_AHEAD.from_now)
  rescue ArgumentError
    false
  end

  def ms?(value) = value.is_a?(Integer) && value.between?(0, LONGEST_MS)

  def app_version?(value) = text?(value, APP_VERSION_CHARS) && !value.empty?

  def platform?(value) = PLATFORMS.include?(value)

  def tools?(value) = value.is_a?(Array) && value.size <= TOOLS && value.all? { text?(it, TOOL_CHARS) && !it.empty? }

  def turns?(value) = value.is_a?(Array) && value.size <= TURNS && value.all? { turn?(it) }

  def turn?(turn)
    turn.is_a?(Hash) && turn.keys.sort == TURN_FIELDS && SPEAKERS.include?(turn["who"]) && ms?(turn["at_ms"]) &&
      [ true, false ].include?(turn["photo"]) && text?(turn["text"], TURN_CHARS) && (!turn["photo"] || turn["text"].empty?)
  end

  def log?(value) = value.is_a?(Array) && value.size <= LOG_LINES && value.all? { log_line?(it) }

  def log_line?(entry) = entry.is_a?(Hash) && entry.keys.sort == LOG_FIELDS && ms?(entry["at_ms"]) && text?(entry["line"], LOG_CHARS)

  def tool_answers?(value) = value.is_a?(Array) && value.size <= TOOL_ANSWERS && value.all? { tool_answer?(it) }

  def tool_answer?(entry)
    entry.is_a?(Hash) && entry.keys.sort == TOOL_ANSWER_FIELDS && ms?(entry["at_ms"]) &&
      text?(entry["tool"], TOOL_CHARS) && !entry["tool"].empty? && text?(entry["answer"], ANSWER_CHARS)
  end

  def car?(car)
    car.nil? || (car.is_a?(Hash) && car.keys.sort == CAR_RULES.keys.sort && CAR_RULES.all? { |field, rule| car[field].nil? || send(rule, car[field]) })
  end

  def year?(value) = value.is_a?(Integer) && YEARS.cover?(value)

  def car_text?(value) = text?(value, CAR_TEXT_CHARS)

  def liters?(value) = value.is_a?(Numeric) && ENGINE_LITERS.cover?(value)

  def fuel?(value) = FUELS.include?(value)

  def codes?(value) = value.is_a?(Array) && value.size <= CODES && value.all? { text?(it, CODE_CHARS) && !it.empty? }
end
