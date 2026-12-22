module DiagnosticLogForm
  BATCH_ID = /\A[A-Za-z0-9_-]{8,64}\z/
  LINES = 1..1_500
  LINE_CHARS = 300
  TOPICS = %w[ble elm scan live garage crash].freeze
  LINE_FIELDS = %w[at line topic].freeze
  DROPPED = 0..1_000_000_000
  YEARS = 1970..2100

  Invalid = Class.new(StandardError)

  RULES = {
    "batch_id" => :batch_id?,
    "app_version" => :app_version?,
    "platform" => :platform?,
    "dropped" => :dropped?,
    "lines" => :lines?
  }.freeze

  module_function

  def parse(body)
    unknown = body.keys - RULES.keys
    raise Invalid, "the log has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, "#{field} is missing or not valid" unless send(rule, body[field]) }
    raise Invalid, "app_version holds a VIN" if VinHash.in_text?(body["app_version"])
    times = body["lines"].map { Time.iso8601(it["at"]) }
    kept = body["lines"].reject { VinHash.in_text?(it["line"]) }
    body.slice(*RULES.keys).merge("lines" => kept, "lines_withheld" => body["lines"].size - kept.size, "first_at" => times.min, "last_at" => times.max, "crashed" => body["lines"].any? { it["topic"] == "crash" })
  end

  def batch_id?(value) = value.is_a?(String) && value.match?(BATCH_ID)

  def app_version?(value) = CallTranscriptForm.app_version?(value)

  def platform?(value) = CallTranscriptForm.platform?(value)

  def dropped?(value) = value.is_a?(Integer) && DROPPED.cover?(value)

  def lines?(value) = value.is_a?(Array) && LINES.cover?(value.size) && value.all? { line?(it) }

  def line?(entry)
    entry.is_a?(Hash) && entry.keys.sort == LINE_FIELDS && at?(entry["at"]) && TOPICS.include?(entry["topic"]) &&
      CallTranscriptForm.text?(entry["line"], LINE_CHARS)
  end

  def at?(value)
    value.is_a?(String) && value.match?(CallTranscriptForm::ZONED_TIME) && YEARS.cover?(Time.iso8601(value).year)
  rescue ArgumentError
    false
  end
end
