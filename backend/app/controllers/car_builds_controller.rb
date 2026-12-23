class CarBuildsController < ApplicationController
  before_action :require_builder

  rescue_from(CarBuild::Invalid) { |error| refuse(error.message, :bad_request) }
  rescue_from(CarBuild::Missing) { refuse("no_build", :not_found) }
  rescue_from(CarBuild::Settled) { refuse("build_is_over", :conflict) }
  rescue_from(CarBuild::OneAtATime) { refuse("one_at_a_time", :conflict) }
  rescue_from(CarBuild::TooManyToday) { refuse("daily_limit", :too_many_requests) }
  rescue_from(CarBuild::AllInstallsLimit) { refuse("all_installs_limit", :too_many_requests) }

  def create
    return refuse("app_check", :forbidden) unless AppCheckPolicy.for(install).allowed?
    build = CarBuild.ask(install, request_body)
    render json: { **build.shown, upload: pass(:photos, build) }, status: :created
  end

  def show
    build = asked_build
    ready = build.ready? ? { car: pass(:car, build) } : {}
    render json: { **build.shown, **ready, finished_builds: CarBuild.finished_for(install) }
  end

  def destroy
    asked_build.give_up!
    head :no_content
  end

  private

  def asked_build = install.car_builds.find_by(build_id: params[:build_id]) || raise(CarBuild::Missing)

  def builder = Rails.configuration.x.car_builder

  def require_builder = builder || refuse("builder_not_configured", :service_unavailable)

  def pass(purpose, build) = CarBuildPass.issue(purpose, build.build_id).offer(builder)

  def refuse(error, status) = render(json: { error: }, status:)
end
