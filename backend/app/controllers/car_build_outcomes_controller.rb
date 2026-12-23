class CarBuildOutcomesController < ApplicationController
  skip_before_action :authenticate_install

  rescue_from(CarBuildOutcome::Unsigned) { head :unauthorized }
  rescue_from(CarBuildOutcome::Invalid) { |error| render json: { error: error.message }, status: :bad_request }
  rescue_from(CarBuild::Missing) { head :gone }

  def create
    CarBuildOutcome.verify!(Rails.configuration.x.car_builder, body: request.raw_post, sent_at: request.headers["X-Otto-Sent-At"], signature: request.headers["X-Otto-Signature"])
    outcome = CarBuildOutcome.parse(request_body)
    CarBuild.finish(outcome)
    Rails.logger.info("car_build state=#{outcome.state} reason=#{outcome.reason || "none"} seconds=#{outcome.seconds}")
    head :no_content
  end
end
