class ReportChecksController < ActionController::API
  include AddressRateLimit

  CHECKS_PER_HOUR = 60
  PAGE = Rails.root.join("app/reports/check.html").read.freeze

  rate_limit_by_address to: CHECKS_PER_HOUR, within: 1.hour, only: :create, with: -> { render json: { error: "too_many_checks" }, status: :too_many_requests }
  rescue_from(ReportSeal::Invalid) { |error| render json: { error: error.message }, status: :bad_request }

  def show
    render html: PAGE.html_safe
  end

  def create
    body = JsonBody.parse(request.raw_post)
    fingerprint = ReportSeal.fingerprint!(body["sha256"])
    seal = ReportSeal.read(body["seal"])
    return render json: { outcome: :unknown_seal } unless seal
    return render json: { outcome: :changed } unless seal.covers?(fingerprint)
    render json: { outcome: :unchanged, sealed_at: seal.sealed_at.iso8601, app_confirmed: seal.app_confirmed }
  end
end
