module FeedbackForm
  SUMMARY_CHARS = 1_000
  USER_SAID_CHARS = 2_000
  APP_VERSION_CHARS = 40
  PLATFORMS = %w[android ios].freeze
  MARKED_TURNS = 5
  MARKS_PER_TURN = 100
  MARK_CHARS = 300
  UUID = /\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/

  Invalid = Class.new(StandardError)

  RULES = {
    "summary" => :summary?,
    "user_said" => :user_said?,
    "app_version" => :app_version?,
    "platform" => :platform?
  }.freeze

  MARKS = { "suggestion" => false, "problem" => true }.freeze

  module_function

  def parse(body)
    kind = body["type"]
    raise Invalid, "type must be one of: #{MARKS.keys.join(", ")}" unless MARKS.key?(kind)
    fields = RULES.keys + [ "type" ] + (MARKS.fetch(kind) ? [ "turn_marks" ] : [])
    unknown = body.keys - fields
    raise Invalid, "a #{kind} has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, "#{field} is missing or not valid" unless send(rule, body[field]) }
    raise Invalid, "turn_marks is missing or not valid" if MARKS.fetch(kind) && !turn_marks?(body["turn_marks"])
    raise Invalid, "the feedback holds a VIN" if body.values_at("summary", "user_said").any? { VinHash.in_text?(it) }
    { "kind" => kind, "turn_marks" => body["turn_marks"], **RULES.keys.to_h { [ it, body[it] ] } }
  end

  def report_id(value)
    return nil if value.nil?
    raise Invalid, "Idempotency-Key must be a UUID" unless value.match?(UUID)
    value.downcase
  end

  def text?(value, chars) = value.is_a?(String) && value.length <= chars && !value.include?("\0")

  def summary?(value) = text?(value, SUMMARY_CHARS) && value.strip.present?

  def user_said?(value) = text?(value, USER_SAID_CHARS)

  def app_version?(value) = text?(value, APP_VERSION_CHARS) && !value.empty?

  def platform?(value) = PLATFORMS.include?(value)

  def turn_marks?(value)
    value.is_a?(Array) && value.size <= MARKED_TURNS &&
      value.all? { |turn| turn.is_a?(Array) && turn.size <= MARKS_PER_TURN && turn.all? { text?(it, MARK_CHARS) } }
  end
end
