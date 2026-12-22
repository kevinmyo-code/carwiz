class VehicleKnowledgeController < ApplicationController
  before_action :count_lookup

  rescue_from(CarFields::Invalid) { |error| render json: { error: error.message }, status: :bad_request }

  def show
    case VehicleKnowledgeLookup.new(NhtsaApi.shared).call(**vehicle)
    in VehicleKnowledgeLookup::Found(match:, pack:)
      render json: KnowledgeAnswer.found(match, pack)
    in VehicleKnowledgeLookup::NotMatched
      render json: { matched_as: "none" }, status: :not_found
    in VehicleKnowledgeLookup::Loading(reason:)
      Rails.logger.info("vehicle_knowledge nhtsa_loading #{reason}")
      render json: { status: "loading", error: "NHTSA is still sending this car's records. Try again in a few seconds." }, status: :service_unavailable
    in VehicleKnowledgeLookup::Unavailable(reason:)
      Rails.logger.warn("vehicle_knowledge nhtsa_unavailable #{reason}")
      render json: { status: "unavailable", error: "NHTSA did not answer and no copy is cached. Try again in a minute." }, status: :service_unavailable
    end
  end

  private

  def count_lookup
    now = Time.current
    return if install.count_knowledge_lookup(at: now) <= KnowledgeLookupHour::PER_HOUR
    response.set_header("Retry-After", (now.beginning_of_hour + 1.hour - now).ceil.to_s)
    render json: { error: "Too many lookups this hour", lookups_per_hour: KnowledgeLookupHour::PER_HOUR }, status: :too_many_requests
  end

  def vehicle
    make, model, model_year = params.expect(:make, :model, :model_year)
    { make: CarFields.name(make, :make), model: CarFields.name(model, :model), model_year: CarFields.model_year(model_year) }
  end
end
