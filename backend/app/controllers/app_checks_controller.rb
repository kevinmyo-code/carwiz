class AppChecksController < ApplicationController
  include InstallRateLimit

  wrap_parameters false
  rate_limit_by_install_and_address error: "too_many_app_checks"

  rescue_from(AppCheckClaim::Invalid) { refuse(:malformed, it) }
  rescue_from(AppCheckChallenge::Invalid) { refuse(:challenge, it) }

  def create
    claim = AppCheckClaim.parse(request.request_parameters)
    challenge = AppCheckChallenge.verify(claim.challenge, install_id: install.id)
    verdict = AppCheckVerifiers.judge(claim, nonce: challenge.nonce)
    standing = install.keep_app_check(verdict, platform: claim.platform, at: Time.current)
    log(:ok, outcome: verdict.outcome, platform: claim.platform, reasons: verdict.reasons.join(","))
    render json: { outcome: standing.outcome }
  end

  private

  def refuse(why, error)
    log(:bad_request, outcome: :refused, why:)
    render json: { error: error.message }, status: :bad_request
  end

  def log(status, **facts)
    fields = { **facts, status: Rack::Utils.status_code(status) }
    Rails.logger.info("app_check #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
