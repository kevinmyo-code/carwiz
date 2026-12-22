module CaseEvidenceForm
  GEARBOXES = %w[Automatic Manual Cvt DualClutch AutomatedManual].freeze
  SPEEDS = 1..20
  MILES_STEP = 5_000
  MOST_MILES = 5_000_000
  MOST_COST_CENTS = 99_999_999
  OUTSIDE_C = -60..215
  PRESSURE_KPA = 0..255
  READING_NAME = /\A[A-Z][A-Za-z0-9]*\z/
  READING_NAME_CHARS = 40
  READINGS = 60
  READING_VALUE = -100_000..100_000
  SAMPLES = 1..1_000_000

  FIELDS = {
    "gearbox" => :gearbox?,
    "speeds" => :speeds?,
    "miles" => :miles?,
    "cost_cents" => :cost_cents?,
    "codes_back" => :codes?,
    "before" => :snapshot?,
    "after" => :snapshot?
  }.freeze

  SNAPSHOT_FIELDS = {
    "stored" => :codes?,
    "pending" => :codes?,
    "permanent" => :codes?,
    "freeze_frame" => :freeze_frame?,
    "outside_c" => :outside_c?,
    "pressure_kpa" => :pressure_kpa?,
    "readings" => :readings?
  }.freeze

  ALWAYS_SET = %w[codes_back].freeze
  FRAME_FIELDS = %w[code values].freeze
  SUMMARY_FIELDS = %w[high low middle samples].freeze

  module_function

  def valid?(evidence)
    fields?(evidence, FIELDS) && ALWAYS_SET.none? { evidence[it].nil? } && texts(evidence).none? { VinHash.in_text?(it) }
  end

  def fields?(value, rules)
    value.is_a?(Hash) && value.keys.sort == rules.keys.sort && rules.all? { |field, rule| value[field].nil? || send(rule, value[field]) }
  end

  def texts(value)
    case value
    when Hash then value.flat_map { |key, held| [ key, *texts(held) ] }
    when Array then value.flat_map { texts(it) }
    when String then [ value ]
    else []
    end
  end

  def gearbox?(value) = GEARBOXES.include?(value)

  def speeds?(value) = value.is_a?(Integer) && SPEEDS.cover?(value)

  def miles?(value) = value.is_a?(Integer) && value.between?(0, MOST_MILES) && (value % MILES_STEP).zero?

  def cost_cents?(value) = value.is_a?(Integer) && value.between?(0, MOST_COST_CENTS)

  def codes?(value) = CallTranscriptForm.codes?(value)

  def snapshot?(value) = fields?(value, SNAPSHOT_FIELDS)

  def freeze_frame?(value)
    value.is_a?(Hash) && value.keys.sort == FRAME_FIELDS && codes?([ value["code"] ]) && by_reading?(value["values"]) { number?(it, READING_VALUE) }
  end

  def outside_c?(value) = number?(value, OUTSIDE_C)

  def pressure_kpa?(value) = number?(value, PRESSURE_KPA)

  def readings?(value) = by_reading?(value) { summary?(it) }

  def by_reading?(value)
    value.is_a?(Hash) && value.size <= READINGS && value.all? { |name, held| reading_name?(name) && yield(held) }
  end

  def reading_name?(name) = name.length <= READING_NAME_CHARS && name.match?(READING_NAME)

  def summary?(value)
    value.is_a?(Hash) && value.keys.sort == SUMMARY_FIELDS && value["samples"].is_a?(Integer) && SAMPLES.cover?(value["samples"]) &&
      value.values_at("low", "middle", "high").all? { number?(it, READING_VALUE) } && value["low"] <= value["middle"] && value["middle"] <= value["high"]
  end

  def number?(value, range) = value.is_a?(Numeric) && range.cover?(value)
end
