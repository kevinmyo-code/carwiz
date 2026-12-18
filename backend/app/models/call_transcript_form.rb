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
  ZONED = /(?:Z|[+-]\d{2}:\d{2})\z/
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
    "log" => :log?
  }.freeze

  ABSENT = { "log" => [] }.freeze

  PROBLEMS = {
    "started_at" => "started_at must be an ISO 8601 time with a zone, from #{CallTranscript::KEPT_FOR.inspect} ago to #{LATEST_START_AHEAD.inspect} ahead"
  }.freeze

  module_function

  def parse(body)
    body = ABSENT.merge(body)
    unknown = body.keys - RULES.keys
    raise Invalid, "the transcript has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, PROBLEMS.fetch(field) { "#{field} is missing or not valid" } unless send(rule, body[field]) }
    raise Invalid, "the transcript holds a VIN outside its turns" if [ body["call_id"], body["app_version"], *body["tools"] ].any? { VinHash.in_text?(it) }
    turns = without_vins(body["turns"], "text")
    log = without_vins(body["log"], "line")
    row = RULES.keys.excluding("turns", "log").to_h { [ it, body[it] ] }
    row.merge("started_at" => Time.iso8601(body["started_at"]), "turns" => turns, "turns_withheld" => body["turns"].size - turns.size,
      "log" => log, "log_withheld" => body["log"].size - log.size)
  end

  def without_vins(entries, field) = entries.reject { VinHash.in_text?(it[field]) }

  def text?(value, chars) = value.is_a?(String) && value.length <= chars && !value.include?("\0")

  def call_id?(value) = TurnId.valid?(value)

  def started_at?(value)
    value.is_a?(String) && value.match?(ZONED) && Time.iso8601(value).between?(CallTranscript::KEPT_FOR.ago, LATEST_START_AHEAD.from_now)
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
end
