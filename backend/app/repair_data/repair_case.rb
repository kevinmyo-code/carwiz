class RepairCase
  CODE = /\A[PCBU][0-3][0-9A-F]{3}\z/
  SNAPSHOTS = %w[before after].freeze
  SNAPSHOT_CODES = %w[stored pending permanent].freeze
  UNKNOWN_CAR = "Unknown car"

  delegate :symptom, :result, :proof, :fixed, :first_guess, :first_guess_verdict, :top_three_verdict, :earned_grade, :waiting?, :first_sent_at, :last_sent_at, to: :outcome

  def initialize(outcome)
    @outcome = outcome
  end

  def to_h
    {
      case_id: outcome.outcome_id,
      first_sent_at: first_sent_at.utc.iso8601,
      last_sent_at: last_sent_at.utc.iso8601,
      platform: outcome.platform,
      app_version: outcome.app_version,
      guess_version:,
      transcript_id:,
      permission:,
      car:,
      codes:,
      symptom:,
      guesses: outcome.ranked,
      repair: fixed,
      result:,
      proof:,
      grade: earned_grade,
      days_to_result: outcome.days_to_result,
      cost_cents: evidence["cost_cents"],
      codes_back: clean_codes(evidence["codes_back"]),
      before: snapshot("before"),
      after: snapshot("after"),
      codes_dropped:
    }
  end

  def year = outcome.car["year"]

  def make = VehicleAliases.make(outcome.car["make"]).presence

  def model = outcome.car["model"]&.squish.presence

  def car_name = make ? [ year, make, model ].compact.join(" ") : UNKNOWN_CAR

  def codes = clean_codes(outcome.codes)

  def guess_version = (outcome.guess_version if checkable?)

  def transcript_id = (outcome.call_transcript_id if checkable?)

  private

  attr_reader :outcome

  def evidence = outcome.evidence || {}

  def allows = SharingTerms.allowed(first_sent_at, last_sent_at)

  def checkable? = allows.include?("check_guesses")

  def permission
    {
      first_sent_under: SharingTerms.at(first_sent_at)&.number,
      last_sent_under: SharingTerms.at(last_sent_at)&.number,
      allows:
    }
  end

  def car
    {
      year:,
      make:,
      model:,
      model_key: ModelName.key(model).presence,
      engine_liters: outcome.car["engine_liters"]&.to_f&.round(1),
      fuel: outcome.car["fuel"],
      gearbox: evidence["gearbox"],
      speeds: evidence["speeds"],
      miles: evidence["miles"]
    }
  end

  def snapshot(moment)
    held = evidence[moment] or return
    held.merge(held.slice(*SNAPSHOT_CODES).transform_values { clean_codes(it) }, "freeze_frame" => freeze_frame(held["freeze_frame"]))
  end

  def freeze_frame(frame)
    code = clean_codes([ frame["code"] ]).first if frame
    frame.merge("code" => code) if code
  end

  def clean_codes(codes) = codes&.map(&:upcase)&.grep(CODE)&.uniq&.sort

  def codes_dropped
    snapshots = evidence.values_at(*SNAPSHOTS).compact
    sent = [ outcome.codes, evidence["codes_back"], *snapshots.flat_map { [ *it.values_at(*SNAPSHOT_CODES), it.dig("freeze_frame", "code") ] } ]
    sent.flatten.compact.count { !it.upcase.match?(CODE) }
  end
end
