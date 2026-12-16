class VehicleKnowledgeController < ApplicationController
  MAX_NAME_LENGTH = 64
  FIRST_MODEL_YEAR = 1950
  MODEL_YEARS_AHEAD = 2

  before_action :count_lookup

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
    { make: name(make, :make), model: name(model, :model), model_year: year(model_year) }
  end

  def name(value, field)
    spaced = value.to_s.squish
    raise ActionController::BadRequest, "#{field} must be 1 to #{MAX_NAME_LENGTH} characters" unless spaced.length.between?(1, MAX_NAME_LENGTH)
    spaced
  end

  def year(value)
    years = FIRST_MODEL_YEAR..(Date.current.year + MODEL_YEARS_AHEAD)
    year = Integer(value.to_s, 10, exception: false)
    raise ActionController::BadRequest, "model_year must be a year from #{years.first} to #{years.last}" unless years.cover?(year)
    year
  end
end
