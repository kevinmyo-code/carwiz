module SharingTerms
  Wording = Data.define(:number, :from, :text, :uses)

  class UnknownUse < StandardError
    def initialize = super("use must be one of #{USES.keys.join(", ")}")
  end

  USES = {
    "score_by_code" => "Score Otto's guesses by trouble code",
    "score_by_car" => "Score Otto's guesses by car, and list the open cases",
    "check_guesses" => "Compare versions of Otto, and read the call behind a guess",
    "learn_repairs" => "Learn what a car reads before and after a repair",
    "answer_owners" => "Use the counts in Otto's answers to other owners",
    "train_model" => "Train a model",
    "share_outside" => "Share with anybody outside Otto",
    "keep_long_term" => "Keep for longer than 1 year"
  }.freeze

  WORDINGS = [
    Wording.new(
      number: 1,
      from: Time.utc(2026, 12, 19, 22, 29, 18),
      text: "To measure how often Otto's first guess and his first three guesses were right, by kind of trouble code.",
      uses: %w[score_by_code].freeze
    ),
    Wording.new(
      number: 2,
      from: Time.utc(2026, 12, 22, 6, 39, 39),
      text: "To measure how often Otto's first guess and his first three guesses were right, by car and by kind of problem, and to see which diagnoses still wait for a result.",
      uses: %w[score_by_code score_by_car].freeze
    ),
    Wording.new(
      number: 3,
      from: Time.utc(2026, 12, 22, 8, 43, 57),
      text: "To measure how often Otto's first guess and his first three guesses were right, by car and by kind of problem, to see which diagnoses still wait for a result, and to learn what the car read before and after each repair.",
      uses: %w[score_by_code score_by_car learn_repairs].freeze
    ),
    Wording.new(
      number: 4,
      from: Time.utc(2026, 12, 24),
      text: "To measure how often Otto's first guess and his first three guesses were right, by car, by kind of problem, and by version of Otto. To read the call behind a guess, and to test new versions of Otto on it. To see which diagnoses still wait for a result. To learn what the car read before and after each repair. To tell other owners how often a repair fixed the same problem, from at least 5 owners of similar cars.",
      uses: %w[score_by_code score_by_car check_guesses learn_repairs answer_owners].freeze
    )
  ].freeze

  IN_FORCE = WORDINGS.zip(WORDINGS.drop(1)).to_h { |wording, following| [ wording, wording.from...following&.from ] }.freeze

  module_function

  def at(time) = WORDINGS.find { IN_FORCE.fetch(it).cover?(time) }

  def allowed(first_sent, last_sent) = [ first_sent, last_sent ].map { at(it)&.uses.to_a }.reduce(:&)

  def periods(use)
    raise UnknownUse unless USES.key?(use)
    IN_FORCE.filter_map { |wording, period| period if wording.uses.include?(use) }
  end
end
