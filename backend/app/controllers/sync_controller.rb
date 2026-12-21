class SyncController < ApplicationController
  include SyncRateLimit
  include SignedIn

  wrap_parameters false
  before_action :no_store

  private

  def process_action(*)
    Rails.logger.silence(Logger::INFO) { super }
  rescue ActionDispatch::Http::Parameters::ParseError, ActionController::BadRequest
    refuse_invalid("the request does not parse")
  end

  def refuse(status, error, **facts)
    log(status, outcome: :refused, why: error)
    render json: { error:, **facts }, status:
  end

  def refuse_invalid(error)
    log(:bad_request, outcome: :refused, why: :not_valid)
    render json: { error: }, status: :bad_request
  end

  def log(status, severity: :info, **facts)
    fields = { store: request.path_parameters[:store], **facts, status: Rack::Utils.status_code(status) }.compact
    Rails.logger.public_send(severity, "#{controller_name} #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
