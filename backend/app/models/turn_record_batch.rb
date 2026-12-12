module TurnRecordBatch
  LIMIT = 50
  RECORD_BYTES = 64_000
  BODY_BYTES = LIMIT * RECORD_BYTES * 5 / 4
  VIN_DIGEST = /\A[0-9a-f]{64}\z/

  Invalid = Class.new(StandardError)

  RULES = {
    "turn_id" => :turn_id?,
    "user_text" => :text?,
    "otto_text" => :text?,
    "tool_calls" => :tool_calls?,
    "step_ms" => :step_ms?,
    "model" => :label?,
    "prompt_version" => :label?,
    "vin_sha256" => :vin_digest?
  }.freeze

  module_function

  def parse(records)
    raise Invalid, "records is not a list" unless records.is_a?(Array)
    raise Invalid, "records is empty" if records.empty?
    raise Invalid, "records holds more than #{LIMIT} records" if records.size > LIMIT
    records.each_with_index.map { |record, index| parse_record(record, "records[#{index}]") }
  end

  def parse_record(record, where)
    raise Invalid, "#{where} is not an object" unless record.is_a?(Hash)
    unknown = record.keys - RULES.keys
    raise Invalid, "#{where} has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, "#{where}.#{field} is missing or not valid" unless send(rule, record[field]) }
    raise Invalid, "#{where} is larger than #{RECORD_BYTES} bytes" if record.to_json.bytesize > RECORD_BYTES
    RULES.keys.to_h { |field| [ field, record[field] ] }
  end

  def turn_id?(value) = TurnId.valid?(value)

  def text?(value) = value.is_a?(String) && !value.include?("\0")

  def label?(value) = text?(value) && !value.empty?

  def vin_digest?(value) = value.nil? || (value.is_a?(String) && value.match?(VIN_DIGEST))

  def tool_calls?(value) = value.is_a?(Array) && value.all? { tool_call?(it) }

  def tool_call?(call)
    call.is_a?(Hash) && call.keys.sort == %w[arguments name result] &&
      label?(call["name"]) && call["arguments"].is_a?(Hash) && json_storable?(call)
  end

  def step_ms?(value)
    value.is_a?(Hash) && value.all? { |step, ms| label?(step) && ms.is_a?(Integer) && ms >= 0 }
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
