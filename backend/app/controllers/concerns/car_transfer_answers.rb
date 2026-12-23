module CarTransferAnswers
  extend ActiveSupport::Concern

  included do
    rescue_from(CarTransfer::Invalid) { |error| render json: { error: error.message }, status: :bad_request }
    rescue_from(CarTransfer::Missing) { render json: { error: "no_transfer" }, status: :not_found }
    rescue_from(CarTransfer::Own) { render json: { error: "own_transfer" }, status: :forbidden }
    rescue_from(CarTransfer::Taken) { render json: { error: "taken" }, status: :conflict }
    rescue_from(CarTransfer::TooMany) { render json: { error: "too_many_open" }, status: :too_many_requests }
    rescue_from(CarTransfer::FullToday) do
      Rails.logger.info("car_transfer all_installs_refused")
      render json: { error: "all_installs_limit" }, status: :too_many_requests
    end
  end
end
