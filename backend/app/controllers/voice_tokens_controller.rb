class VoiceTokensController < ApplicationController
  def create
    keys = VoiceKeys.configured
    return refuse(:service_unavailable, :no_secrets, "the backend has no direct voice secrets: #{VoiceKeys.missing.join(", ")}") unless keys

    day = Date.current
    month = MonthAllowance.of(install, day:)
    return refuse(:too_many_requests, :spend_limit, "this month's spend cap is used", **month.usage, resets_at: month.resets_at) if month.used_up?

    if UsageTurn.where(kind: TurnCap::VOICE_KEY, day:).count >= TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT
      return refuse(:too_many_requests, :all_installs_limit, "today's voice keys for all installs are used", resets_at: TalkAllowance.resets_at(day))
    end

    talk = TalkAllowance.of(install, day:)
    return refuse(:too_many_requests, :talk_limit, "today's talk minutes are used", **talk.usage) if talk.used_up?

    count = install.count_turn("voice-key-#{SecureRandom.uuid}", day:, cap: TurnCap.voice_key)
    return refuse(:too_many_requests, :daily_limit, "today's voice key limit is reached", **count.usage, **talk.usage) if count.outcome == :refused

    minted = keys.mint
    log(:created, outcome: :minted)
    render json: minted.merge(count.usage, talk.usage, month.usage), status: :created
  rescue VoiceKeys::Unavailable => e
    refuse(:bad_gateway, :vendor, e.message)
  end

  private

  def refuse(status, why, error, **usage)
    log(status, outcome: :refused, why:)
    render json: { error:, why:, **usage }, status:
  end

  def log(status, **facts)
    fields = { **facts, status: Rack::Utils.status_code(status) }
    Rails.logger.info("voice_keys #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
