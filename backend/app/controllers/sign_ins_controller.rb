class SignInsController < ApplicationController
  include SignInRateLimit

  def create
    nonce_digest = install.take_sign_in_nonce(Time.current)
    provider = Rails.configuration.x.sign_in_providers[request_body["provider"]]
    return refuse(:bad_request, :unknown_provider) unless provider
    return refuse(:unauthorized, :no_nonce) unless nonce_digest
    return refuse(:service_unavailable, :provider_not_configured) unless provider.configured?

    identity = IdentityToken.verify(request_body["id_token"].to_s, provider:, nonce_digest:, keys: JwksCache.for(provider))
    found = install.sign_in_as(identity)
    log(:ok, outcome: :signed_in, provider: provider.name, new_user: found.new_user)
    render json: { **found.user.profile, new_user: found.new_user }
  rescue IdentityToken::Invalid
    refuse(:unauthorized, :invalid_token)
  rescue JwksCache::Unavailable
    refuse(:service_unavailable, :provider_unavailable)
  end

  def destroy
    install.sign_out
    head :no_content
  end

  private

  def refuse(status, error)
    log(status, outcome: :refused, why: error)
    render json: { error: }, status:
  end

  def log(status, **facts)
    fields = { **facts, status: Rack::Utils.status_code(status) }
    Rails.logger.info("sign_in #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
