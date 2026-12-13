class VehicleKnowledgeLookup
  Found = Data.define(:match, :pack)
  NotMatched = Data.define
  Unavailable = Data.define(:reason)

  def initialize(api)
    @api = api
  end

  def call(make:, model:, model_year:)
    make = VehicleAliases.make(make)
    match = ModelMatcher.match(make:, model:, listed: model_list(make, model_year).models)
    return NotMatched.new if match.none?
    Found.new(match, pack(make, model_year, match.nhtsa_models))
  rescue NhtsaApi::Unavailable => error
    Unavailable.new(error.message)
  end

  private

  def model_list(make, model_year)
    NhtsaCache.read(
      "nhtsa_model_list/#{make}/#{model_year}",
      kept: -> { NhtsaModelList.find_by(make:, model_year:) },
      refresh: -> { NhtsaModelList.store(make:, model_year:, models: @api.models(make:, model_year:)) }
    )
  end

  def pack(make, model_year, nhtsa_models)
    key = { make:, model_year:, nhtsa_models: }
    NhtsaCache.read(
      "vehicle_knowledge_pack/#{key.to_json}",
      kept: -> { VehicleKnowledgePack.find_by(key) },
      refresh: -> { VehicleKnowledgePack.store(**key, fetched: NhtsaPack.fetch(@api, **key)) }
    )
  end
end
