class ModelMatcher
  def self.match(make:, model:, listed:) = new(make:, model:, listed:).match

  def initialize(make:, model:, listed:)
    @make = make
    @spaced = ModelName.spaced(model)
    @key = ModelName.key(model)
    @listed = listed
  end

  def match
    exact || normalized || aliased || family || ModelMatch.none
  end

  private

  def exact
    found(:exact, @listed & [ @spaced ])
  end

  def normalized
    found(:normalized, @listed.select { ModelName.key(it) == @key })
  end

  def aliased
    patterns = VehicleAliases.listed_patterns(make: @make, model: @spaced)
    named = @listed.select { |name| patterns.any? { it.match?(name) } }
    found(:alias, named.empty? ? [] : named + [ @spaced ])
  end

  def family
    found(:family, @listed.flat_map { |name| (base = family_base(name)) ? [ name, base ] : [] })
  end

  def family_base(name)
    words = ModelName.words(name)
    (1...words.length).each do |count|
      base = words.first(count)
      return base.join(" ") if ModelName.key(base.join) == @key
    end
    nil
  end

  def found(kind, names)
    ModelMatch.new(kind:, nhtsa_models: names.uniq.sort) if names.any?
  end
end
