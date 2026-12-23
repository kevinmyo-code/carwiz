module VehicleAliases
  ModelAlias = Data.define(:make, :spoken, :listed)

  TWO_WORD_MAKES = [ "ALFA ROMEO", "AM GENERAL", "ASTON MARTIN", "LAND ROVER", "MERCEDES-BENZ", "MERCEDES-MAYBACH", "ROLLS-ROYCE" ].freeze

  MAKES = TWO_WORD_MAKES.index_by { ModelName.key(it) }.merge(
    "CHEVY" => "CHEVROLET",
    "VW" => "VOLKSWAGEN",
    "MERCEDES" => "MERCEDES-BENZ",
    "BENZ" => "MERCEDES-BENZ"
  ).freeze

  MODELS = [
    ModelAlias.new(make: "BMW", spoken: /\A(?<series>[1-8])\d\d[A-Z]*\z/, listed: '\A%<series>s SERIES\z'),
    ModelAlias.new(make: "BMW", spoken: /\A(?<series>[1-8])SERIES\z/, listed: '\A%<series>s\d\d'),
    ModelAlias.new(make: "MERCEDES-BENZ", spoken: /\A(?<class>[A-Z]{1,3})\d{2,3}[A-Z0-9]*\z/, listed: '\A%<class>s-CLASS\z')
  ].freeze

  def self.make(name) = MAKES.fetch(ModelName.key(name)) { ModelName.spaced(name) }

  def self.listed_patterns(make:, model:)
    key = ModelName.key(model)
    MODELS.filter_map do |entry|
      found = entry.make == make && entry.spoken.match(key)
      Regexp.new(format(entry.listed, **found.named_captures.transform_keys(&:to_sym))) if found
    end
  end
end
