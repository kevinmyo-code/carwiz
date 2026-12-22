module SyncForm
  UUID = /\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/
  WHOLE_NUMBER = /\A\d+\z/
  RECORD_ID = /\A[A-Za-z0-9_-]{22}\z/
  RECORDS = 1..200
  SEALED_BYTES = 29..131_072
  PUSH_FIELDS = %w[key_id after records].freeze
  RECORD_FIELDS = %w[id sealed].freeze

  Invalid = Class.new(StandardError)

  module_function

  def pull(query)
    after = query["after"]
    raise Invalid, "after is missing or not a whole number" unless after.is_a?(String) && after.match?(WHOLE_NUMBER)
    { key_id: key_id(query["key_id"]), after: Integer(after, 10) }
  end

  def push(body)
    unknown = body.keys - PUSH_FIELDS
    raise Invalid, "the push has unknown fields: #{unknown.join(", ")}" if unknown.any?
    after = body["after"]
    raise Invalid, "after is missing or not a whole number" unless after.is_a?(Integer) && after >= 0
    { key_id: key_id(body["key_id"]), after:, records: records(body["records"]) }
  end

  def key_id(value)
    raise Invalid, "key_id is missing or not a UUID" unless value.is_a?(String) && value.match?(UUID)
    value
  end

  def records(value)
    raise Invalid, "records must hold #{RECORDS.min} to #{RECORDS.max} records" unless value.is_a?(Array) && RECORDS.cover?(value.size)
    records = value.map { record(it) }
    raise Invalid, "records holds the same id twice" unless records.uniq { it[:record_id] }.size == records.size
    records
  end

  def record(value)
    raise Invalid, "each record must hold exactly id and sealed" unless value.is_a?(Hash) && value.keys.sort == RECORD_FIELDS
    raise Invalid, "a record id is not 22 base64url characters" unless value["id"].is_a?(String) && value["id"].match?(RECORD_ID)
    { record_id: value["id"], sealed: value["sealed"].nil? ? nil : sealed(value["sealed"]) }
  end

  def sealed(value)
    bytes = value.unpack1("m0") if value.is_a?(String)
    raise Invalid, "sealed must be #{SEALED_BYTES.min} to #{SEALED_BYTES.max} bytes in base64, or null" unless bytes && SEALED_BYTES.cover?(bytes.bytesize)
    bytes
  rescue ArgumentError
    raise Invalid, "sealed is not strict base64"
  end
end
