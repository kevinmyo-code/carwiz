class VoiceTokensController < ApplicationController
  def create
    keys = VoiceKeys.configured
    return refuse(:service_unavailable, :no_secrets, "the backend has no direct voice secrets: #{VoiceKeys.missing.join(", ")}") unless keys

    count = install.count_turn("voice-key-#{SecureRandom.uuid}", day: Date.current, cap: TurnCap.voice_key)
    return refuse(:too_many_requests, :daily_limit, "today's voice key limit is reached", **count.usage) if count.outcome == :refused

    minted = keys.mint
    log(:created, outcome: :minted)
    render json: minted.merge(count.usage), status: :created
  rescue VoiceKeys::Unavailable => e
    refuse(:bad_gateway, :vendor, e.message)
  end

  private

  def refuse(status, why, error, **usage)
    log(status, outcome: :refused, why:)
    render json: { error:, **usage }, status:
  end

  def log(status, **facts)
    fields = { **facts, status: Rack::Utils.status_code(status) }
    Rails.logger.info("voice_keys #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
