module CallRatingForm
  WHYS = {
    "good" => [ nil ].freeze,
    "bad" => %w[not_asked not_said misheard wrong_diagnosis too_slow something_else].freeze
  }.freeze
  FIELDS = %w[verdict why].freeze

  Invalid = Class.new(StandardError)

  module_function

  def parse(body)
    raise Invalid, "a rating holds exactly #{FIELDS.join(" and ")}" unless body.keys.sort == FIELDS
    raise Invalid, "verdict is not valid" unless WHYS.key?(body["verdict"])
    raise Invalid, "why does not fit the verdict" unless WHYS.fetch(body["verdict"]).include?(body["why"])
    { "rating" => body["verdict"], "rating_why" => body["why"] }
  end
end
