module TurnRecordBatch
  LIMIT = 50
  RECORD_BYTES = 64_000
  BODY_BYTES = LIMIT * RECORD_BYTES * 5 / 4
  VIN_CHARACTER = "[A-HJ-NPR-Z0-9]"
  VIN = /\A#{VIN_CHARACTER}{17}\z/
  VIN_IN_TEXT = /(?<![A-Za-z0-9])#{VIN_CHARACTER}{17}(?![A-Za-z0-9])/i

  Invalid = Class.new(StandardError)

  RULES = {
    "turn_id" => :turn_id?,
    "user_text" => :text?,
    "otto_text" => :text?,
    "tool_calls" => :tool_calls?,
    "step_ms" => :step_ms?,
    "model" => :label?,
    "prompt_version" => :label?,
    "vin" => :vin?
  }.freeze

  module_function

  def parse(records, vin_key:)
    raise Invalid, "records is not a list" unless records.is_a?(Array)
    raise Invalid, "records is empty" if records.empty?
    raise Invalid, "records holds more than #{LIMIT} records" if records.size > LIMIT
    records.each_with_index.map { |record, index| parse_record(record, "records[#{index}]", vin_key:) }
  end

  def parse_record(record, where, vin_key:)
    raise Invalid, "#{where} is not an object" unless record.is_a?(Hash)
    unknown = record.keys - RULES.keys
    raise Invalid, "#{where} has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, "#{where}.#{field} is missing or not valid" unless send(rule, record[field]) }
    raise Invalid, "#{where} holds a VIN outside the vin field" if holds_vin?(record.except("vin"))
    raise Invalid, "#{where} is larger than #{RECORD_BYTES} bytes" if record.to_json.bytesize > RECORD_BYTES
    row = RULES.keys.excluding("vin").to_h { |field| [ field, record[field] ] }
    row.merge("vin_hmac" => VinHash.of(record["vin"], key: vin_key))
  end

  def turn_id?(value) = TurnId.valid?(value)

  def text?(value) = value.is_a?(String) && !value.include?("\0")

  def label?(value) = text?(value) && !value.empty?

  def vin?(value) = value.nil? || (value.is_a?(String) && value.match?(VIN))

  def tool_calls?(value) = value.is_a?(Array) && value.all? { tool_call?(it) }

  def tool_call?(call)
    call.is_a?(Hash) && call.keys.sort == %w[arguments name result] &&
      label?(call["name"]) && call["arguments"].is_a?(Hash) && json_storable?(call)
  end

  def step_ms?(value)
    value.is_a?(Hash) && value.all? { |step, ms| label?(step) && ms.is_a?(Integer) && ms >= 0 }
  end

  def holds_vin?(value)
    case value
    when Array then value.any? { holds_vin?(it) }
    when Hash then value.any? { |key, item| holds_vin?(key) || holds_vin?(item) }
    else value.to_s.match?(VIN_IN_TEXT)
    end
  end

  def json_storable?(value)
    case value
    when String then text?(value)
    when Array then value.all? { json_storable?(it) }
    when Hash then value.all? { |key, item| text?(key) && json_storable?(item) }
    else true
    end
  end
end
