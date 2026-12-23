class VoiceTokensController < ApplicationController
  include AddressRateLimit

  REQUESTS_PER_HOUR = 120

  rate_limit to: REQUESTS_PER_HOUR, within: 1.hour, only: :create, store: STORE,
    by: -> { [ AddressRateLimit.key(request.remote_ip), this_hour ] },
    with: -> { refuse(:too_many_requests, :address_limit, "this address asked for too many voice keys this hour", resets_at: this_hour.advance(hours: 1).iso8601) }

  def show
    return refuse_test_device if install.test_lab?

    render json: { bedrock: { region: Rails.configuration.x.bedrock_region }, **anthropic_offer, **AppCheckPolicy.for(install).offer }
  end

  def create
    keys = VoiceKeys.configured
    return refuse(:service_unavailable, :no_secrets, "the backend has no direct voice secrets: #{VoiceKeys.missing.join(", ")}") unless keys

    return refuse_test_device if install.test_lab?

    app_check = AppCheckPolicy.for(install)
    return refuse(:forbidden, :app_check, "this install has not passed the app check, so it gets no voice keys", **app_check.offer) unless app_check.allowed?

    day = Date.current
    month = MonthAllowance.of(install, day:)
    return refuse(:too_many_requests, :spend_limit, "this month's spend cap is used", **month.usage, resets_at: month.resets_at) if month.used_up?
    return refuse_all_installs(day) if VoiceKeyDay.used_up?(day)

    talk = TalkAllowance.of(install, day:)
    return refuse(:too_many_requests, :talk_limit, "today's talk minutes are used", **talk.usage) if talk.used_up?

    cap = TurnCap.voice_key
    used = install.turns_on(day, cap.kind)
    return refuse_daily(cap.usage(used), talk) if used >= cap.limit

    minted = keys.mint
    count = install.take_voice_key(day:)
    case count.outcome
    when :daily_limit then refuse_daily(count.usage, talk)
    when :all_installs_limit then refuse_all_installs(day)
    else
      log(:created, outcome: :minted)
      render json: minted.merge(count.usage, talk.usage, month.usage, app_check.offer), status: :created
    end
  rescue VoiceKeys::Unavailable => e
    refuse(:bad_gateway, :vendor, e.message)
  end

  private

  def anthropic_offer = Rails.configuration.x.anthropic_phone_sign_in ? { anthropic: { ready: true } } : {}

  def this_hour = Time.current.beginning_of_hour

  def refuse_test_device = refuse(:forbidden, :test_device, "this install is a Google Play test device, so it gets no voice keys")

  def refuse_daily(usage, talk) = refuse(:too_many_requests, :daily_limit, "today's voice key limit is reached", **usage, **talk.usage)

  def refuse_all_installs(day) = refuse(:too_many_requests, :all_installs_limit, "today's voice keys for all installs are used", resets_at: TalkAllowance.resets_at(day))

  def refuse(status, why, error, **usage)
    log(status, outcome: :refused, why:)
    render json: { error:, why:, **usage }, status:
  end

  def log(status, **facts)
    fields = { **facts, status: Rack::Utils.status_code(status) }
    Rails.logger.info("voice_keys #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
