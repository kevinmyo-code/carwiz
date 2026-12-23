module DiagnosisOutcomeForm
  OUTCOME_ID = /\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/
  KIND = /\A[a-z][a-z0-9]*(?:_[a-z0-9]+)*\z/
  KIND_CHARS = 40
  RANKED = 1..5
  RESULTS = %w[confirmed failed].freeze
  PROOFS = %w[scan driver].freeze
  GRADES = (DiagnosisOutcome::COUNTED_GRADES + DiagnosisOutcome::LEFT_OUT_GRADES).freeze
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

  CASE_RULES = RULES.except("outcome_id").merge("result" => :case_result?).freeze

  OPTIONAL_RULES = {
    "grade" => :grade?,
    "evidence" => :evidence?,
    "call_id" => :call_id?,
    "guess_version" => :app_version?
  }.freeze

  ABSENT = OPTIONAL_RULES.transform_values { nil }.freeze

  JUDGED = { "fixed" => :kind?, "proof" => :proof?, "days_to_result" => :days? }.freeze

  RESULT_RULES = {
    "open" => { "fixed" => :absent?, "proof" => :absent?, "days_to_result" => :absent? }.freeze,
    "fixed" => { "fixed" => :kind?, "proof" => :driver_or_absent?, "days_to_result" => :absent? }.freeze,
    "confirmed" => JUDGED,
    "failed" => JUDGED
  }.freeze

  PROBLEM_RULES = {
    with_codes: { "codes" => :codes?, "symptom" => :absent? }.freeze,
    without_codes: { "codes" => :no_codes?, "symptom" => :kind? }.freeze
  }.freeze

  module_function

  def parse(body) = checked(body, RULES).merge("proof" => "scan")

  def parse_case(outcome_id, body)
    raise Invalid, "outcome_id is not valid" unless outcome_id?(outcome_id)
    optional = body.slice(*OPTIONAL_RULES.keys)
    optional.each { |field, value| raise Invalid, "#{field} is not valid" unless send(OPTIONAL_RULES.fetch(field), value) }
    fields = body.except(*OPTIONAL_RULES.keys)
    checked(fields, case_rules(fields)).merge(ABSENT, optional, "outcome_id" => outcome_id)
  end

  def case_rules(body)
    CASE_RULES.merge(PROBLEM_RULES.fetch(no_codes?(body["codes"]) ? :without_codes : :with_codes), RESULT_RULES.fetch(body["result"], JUDGED))
  end

  def checked(body, rules)
    unknown = body.keys - rules.keys
    raise Invalid, "the outcome has unknown fields: #{unknown.join(", ")}" if unknown.any?
    rules.each { |field, rule| raise Invalid, "#{field} is missing or not valid" unless body.key?(field) && send(rule, body[field]) }
    raise Invalid, "the outcome holds a VIN" if [ body["car"]["make"], body["car"]["model"], *body["codes"] ].compact.any? { VinHash.in_text?(it) }
    body.slice(*rules.keys)
  end

  def outcome_id?(value) = value.is_a?(String) && value.match?(OUTCOME_ID)

  def car?(car)
    car.is_a?(Hash) && car.keys.sort == CAR_RULES.keys.sort && CAR_RULES.all? { |field, rule| car[field].nil? || CallTranscriptForm.send(rule, car[field]) }
  end

  def codes?(value) = CallTranscriptForm.codes?(value) && !value.empty?

  def no_codes?(value) = value == []

  def ranked?(value) = value.is_a?(Array) && RANKED.cover?(value.size) && value.all? { kind?(it) } && value.uniq.size == value.size

  def kind?(value) = value.is_a?(String) && value.length <= KIND_CHARS && value.match?(KIND)

  def result?(value) = RESULTS.include?(value)

  def case_result?(value) = RESULT_RULES.key?(value)

  def proof?(value) = PROOFS.include?(value)

  def grade?(value) = GRADES.include?(value)

  def evidence?(value) = CaseEvidenceForm.valid?(value)

  def call_id?(value) = CallTranscriptForm.call_id?(value)

  def driver_or_absent?(value) = value == "driver" || absent?(value)

  def absent?(value) = value.nil?

  def days?(value) = value.is_a?(Integer) && value.between?(0, LONGEST_DAYS)

  def app_version?(value) = CallTranscriptForm.app_version?(value)

  def platform?(value) = CallTranscriptForm.platform?(value)
end
