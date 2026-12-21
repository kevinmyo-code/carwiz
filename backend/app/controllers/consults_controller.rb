class ConsultsController < ApplicationController
  STATUS = { reused: :ok, reserved: :created, in_progress: :conflict, refused: :too_many_requests }.freeze

  def create
    ask = ConsultAsk.parse(request.request_parameters)
    return refuse_unchecked(ask) unless AppCheckPolicy.for(install).allowed?

    slot = install.reserve_consult(ask.findings_hmac(Rails.configuration.x.vin_hash_key), why: ask.why, day: Date.current)
    case slot.outcome
    when :refused then reply(ask, slot, counts(slot))
    when :in_progress then reply(ask, slot, { in_progress: true, **counts(slot) })
    when :reused then reply(ask, slot, { answer: slot.consult.answer, reused: true, **counts(slot) })
    when :reserved then consult(ask, slot)
    end
  end

  private

  def consult(ask, slot)
    saved = false
    answer = answer_of(ask.prompt)
    slot.consult.update!(answer:)
    saved = true
    reply(ask, slot, { answer:, reused: false, **counts(slot) })
  rescue OpusConsult::NoAnswer, NeonConsult::NoAnswer => e
    fail(ask, e, :bad_gateway)
  rescue *VendorHttp::UPSTREAM_DOWN => e
    fail(ask, e, :gateway_timeout)
  ensure
    Consult.where(id: slot.consult.id).delete_all unless saved
  end

  def answer_of(prompt)
    opus = OpusConsult.configured
    return fall_back(prompt, "opus_unconfigured") unless opus
    opus.answer(prompt)
  rescue OpusConsult::Refused
    fall_back(prompt, "opus_refused")
  end

  def fall_back(prompt, why)
    Rails.logger.info("consult_fallback model=#{NeonConsult::MODEL} why=#{why}")
    NeonConsult.new.answer(prompt)
  end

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

  def fail(ask, error, status)
    log(ask, :failed, status, failed: error.class.name)
    render json: { error: status == :bad_gateway ? "the consult model gave no answer" : "the consult model did not answer" }, status:
  end

  def log(ask, outcome, status, **facts)
    fields = { why: ask.why, outcome:, status: Rack::Utils.status_code(status), **facts }
    Rails.logger.info("consult #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
