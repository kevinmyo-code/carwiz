class ModelMatcher
  RULES = { exact: :exact, normalized: :normalized, alias: :spoken_alias, family: :spoken_family }.freeze

  def self.match(make:, model:, listed:) = new(make:, model:, listed:).match

  def initialize(make:, model:, listed:)
    @make = make
    @spaced = ModelName.spaced(model)
    @key = ModelName.key(model)
    @listed = listed
  end

  def match
    RULES.each do |kind, rule|
      names = send(rule)
      return ModelMatch.new(kind:, nhtsa_models: (names + names.flat_map { related(it) }).uniq.sort) if names.any?
    end
    ModelMatch.none
  end

  private

  def exact = @listed & [ @spaced ]

  def normalized = @listed.select { ModelName.key(it) == @key }

  def spoken_alias = aliased(@spaced)

  def spoken_family = family(@spaced)

  def related(name) = aliased(name) + family(name) + bases(name)

  def aliased(name)
    patterns = VehicleAliases.listed_patterns(make: @make, model: name)
    named = @listed.select { |listed| patterns.any? { it.match?(listed) } }
    named.empty? ? [] : named + [ name ]
  end

  def family(name)
    key = ModelName.key(name)
    @listed.flat_map { |listed| (base = family_base(listed, key)) ? [ listed, base ] : [] }
  end

  def family_base(listed, key)
    words = ModelName.words(listed)
    (1...words.length).each do |count|
      base = words.first(count)
      return base.join(" ") if ModelName.key(base.join) == key
    end
    nil
  end

  def bases(name)
    words = ModelName.words(name)
    (1...words.length).map { words.first(it).join(" ") } & @listed
  end
end
