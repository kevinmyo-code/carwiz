class VehicleKnowledgeLookup
  ANSWER_WAIT_S = 3
  FETCH_BUDGET_S = 30

  Found = Data.define(:match, :pack)
  NotMatched = Data.define
  Loading = Data.define(:reason)
  Unavailable = Data.define(:reason)
  Kept = Data.define(:answer, :fresh)

  def initialize(api, answer_wait_s: ANSWER_WAIT_S, fetch_budget_s: FETCH_BUDGET_S)
    @api = api
    @answer_wait_s = answer_wait_s
    @fetch_budget_s = fetch_budget_s
  end

  def call(make:, model:, model_year:)
    make = VehicleAliases.make(make)
    kept = kept(make, model, model_year)
    return kept.answer if kept&.fresh
    lock_name = "vehicle_knowledge/#{make}/#{model_year}/#{ModelName.key(model)}"
    case NhtsaFetch.await(lock_name, @answer_wait_s) { fetch(@api.within(@fetch_budget_s), make, model, model_year) }
    in NhtsaFetch::Fetching(reason:) then kept&.answer || Loading.new(reason)
    in NhtsaFetch::Missed(reason:) then kept&.answer || Unavailable.new(reason)
    in answer then answer
    end
  end

  private

  def kept(make, model, model_year)
    ActiveRecord::Base.uncached do
      list = NhtsaModelList.find_by(make:, model_year:) or next
      match = ModelMatcher.match(make:, model:, listed: list.models)
      next Kept.new(NotMatched.new, NhtsaCache.fresh?(list)) if match.none?
      pack = VehicleKnowledgePack.find_by(make:, model_year:, nhtsa_models: match.nhtsa_models) or next
      Kept.new(Found.new(match, pack), NhtsaCache.fresh?(list) && NhtsaCache.fresh?(pack))
    end
  end

  def fetch(api, make, model, model_year)
    list = fresh(NhtsaModelList.find_by(make:, model_year:)) || stored_list(api, make, model_year)
    match = list ? ModelMatcher.match(make:, model:, listed: list.models) : ModelMatch.none
    return NotMatched.new if match.none?
    key = { make:, model_year:, nhtsa_models: match.nhtsa_models }
    Found.new(match, fresh(VehicleKnowledgePack.find_by(key)) || VehicleKnowledgePack.store(**key, fetched: NhtsaPack.fetch(api, **key)))
  end

  def stored_list(api, make, model_year)
    models = api.models(make:, model_year:)
    NhtsaModelList.store(make:, model_year:, models:) if models.any?
  end

  def fresh(record) = (record if record && NhtsaCache.fresh?(record))
end
