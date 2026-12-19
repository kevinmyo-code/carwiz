module DiagnosisOutcomeForm
  OUTCOME_ID = /\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/
  KIND = /\A[a-z][a-z0-9]*(?:_[a-z0-9]+)*\z/
  KIND_CHARS = 40
  RANKED = 1..5
  RESULTS = %w[confirmed failed].freeze
  LONGEST_DAYS = 3_650
  CAR_RULES = CallTranscriptForm::CAR_RULES.except("codes").freeze

  Invalid = Class.new(StandardError)

  RULES = {
    "outcome_id" => :outcome_id?,
    "car" => :car?,
    "codes" => :codes?,
    "ranked" => :ranked?,
    "fixed" => :kind?,
    "result" => :result?,
    "days_to_result" => :days?,
    "app_version" => :app_version?,
    "platform" => :platform?
  }.freeze

  module_function

  def parse(body)
    unknown = body.keys - RULES.keys
    raise Invalid, "the outcome has unknown fields: #{unknown.join(", ")}" if unknown.any?
    RULES.each { |field, rule| raise Invalid, "#{field} is missing or not valid" unless send(rule, body[field]) }
    raise Invalid, "the outcome holds a VIN" if [ body["car"]["make"], body["car"]["model"], *body["codes"] ].compact.any? { VinHash.in_text?(it) }
    body.slice(*RULES.keys)
  end

  def outcome_id?(value) = value.is_a?(String) && value.match?(OUTCOME_ID)

  def car?(car)
    car.is_a?(Hash) && car.keys.sort == CAR_RULES.keys.sort && CAR_RULES.all? { |field, rule| car[field].nil? || CallTranscriptForm.send(rule, car[field]) }
  end

  def codes?(value) = CallTranscriptForm.codes?(value) && !value.empty?

  def ranked?(value) = value.is_a?(Array) && RANKED.cover?(value.size) && value.all? { kind?(it) } && value.uniq.size == value.size

  def kind?(value) = value.is_a?(String) && value.length <= KIND_CHARS && value.match?(KIND)

  def result?(value) = RESULTS.include?(value)

  def days?(value) = value.is_a?(Integer) && value.between?(0, LONGEST_DAYS)

  def app_version?(value) = CallTranscriptForm.app_version?(value)

  def platform?(value) = CallTranscriptForm.platform?(value)
end
