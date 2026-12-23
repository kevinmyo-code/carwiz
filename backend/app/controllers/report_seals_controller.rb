class ReportSealsController < ApplicationController
  include InstallRateLimit

  rate_limit_by_install_and_address error: "too_many_reports"
  rescue_from(ReportSeal::Invalid) { |error| render json: { error: error.message }, status: :bad_request }

  def create
    fingerprint = ReportSeal.fingerprint!(request_body["sha256"])
    seal = ReportSeal.new(fingerprint:, sealed_at: Time.current, app_confirmed: install.app_check&.passed? || false)
    render json: { seal: seal.token }, status: :created
  end
end
