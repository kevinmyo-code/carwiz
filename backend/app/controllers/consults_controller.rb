class ConsultsController < ApplicationController
  STATUS = { reused: :ok, reserved: :created, in_progress: :conflict, refused: :too_many_requests, all_installs_refused: :too_many_requests }.freeze

  def create
    ask = ConsultAsk.parse(request_body)
    return refuse_unchecked(ask) unless AppCheckPolicy.for(install).allowed?

    slot = install.reserve_consult(ask.findings_hmac(Rails.configuration.x.vin_hash_key), why: ask.why, day: Date.current)
    case slot.outcome
    when :refused then reply(ask, slot, counts(slot))
    when :all_installs_refused then reply(ask, slot, { error: "today's consults for all installs are used", why: :all_installs_limit })
    when :in_progress then reply(ask, slot, { in_progress: true, **counts(slot) })
    when :reused then reply(ask, slot, { **answered(ask, slot.consult), reused: true, **counts(slot) })
    when :reserved then consult(ask, slot)
    end
  end

  private

  def consult(ask, slot)
    slot.consult.settle { ConsultRun.answer(ask) }
    reply(ask, slot, { **answered(ask, slot.consult), reused: false, **counts(slot) })
  rescue *ConsultRun::FAILED => e
    fail(ask, e)
  end

  def answered(ask, consult) = ask.talk ? { answer: consult.answer, sources: consult.sources } : { answer: consult.answer }

  def refuse_unchecked(ask)
    log(ask, :refused, :forbidden, refused_for: :app_check)
    render json: { error: "this install has not passed the app check, so it gets no consults", why: :app_check }, status: :forbidden
  end

  def counts(slot) = { consults_today: slot.used, daily_consult_limit: slot.limit }

  def reply(ask, slot, body)
    status = STATUS.fetch(slot.outcome)
    log(ask, slot.outcome, status)
    render json: body, status:
  end

  def fail(ask, error)
    status, words = case error
    when ConsultRun::Full then [ :service_unavailable, "too many consults are running" ]
    when *VendorHttp::UPSTREAM_DOWN then [ :gateway_timeout, "the consult model did not answer" ]
    else [ :bad_gateway, "the consult model gave no answer" ]
    end
    log(ask, :failed, status, failed: error.class.name)
    render json: { error: words }, status:
  end

  def log(ask, outcome, status, **facts)
    fields = { why: ask.why, outcome:, status: Rack::Utils.status_code(status), **facts }
    Rails.logger.info("consult #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
