class ConsultsController < ApplicationController
  STATUS = { reused: :ok, reserved: :created, refused: :too_many_requests }.freeze
  UPSTREAM_DOWN = [ *GeminiRelay::UPSTREAM_DOWN, JSON::ParserError ].freeze

  def create
    ask = ConsultAsk.parse(request.request_parameters)
    slot = install.reserve_consult(ask.findings_hmac(Rails.configuration.x.vin_hash_key), why: ask.why, day: Date.current)
    case slot.outcome
    when :refused then reply(ask, slot, counts(slot))
    when :reused then reply(ask, slot, { answer: slot.consult.answer, reused: true, **counts(slot) })
    when :reserved then consult(ask, slot)
    end
  end

  private

  def consult(ask, slot)
    answer = NeonConsult.new.answer(ask.prompt)
    slot.consult.update!(answer:)
    reply(ask, slot, { answer:, reused: false, **counts(slot) })
  rescue NeonConsult::NoAnswer, *UPSTREAM_DOWN => e
    Consult.where(id: slot.consult.id).delete_all
    fail(ask, e, e.is_a?(NeonConsult::NoAnswer) ? :bad_gateway : :gateway_timeout)
  end

  def counts(slot) = { consults_today: slot.used, daily_consult_limit: slot.limit }

  def reply(ask, slot, body)
    status = STATUS.fetch(slot.outcome)
    log(ask, slot.outcome, status)
    render json: body, status:
  end

  def fail(ask, error, status)
    log(ask, :failed, status, failed: error.class.name)
    render json: { error: status == :bad_gateway ? "the consult model gave no answer" : "gemini did not answer" }, status:
  end

  def log(ask, outcome, status, **facts)
    fields = { why: ask.why, outcome:, status: Rack::Utils.status_code(status), **facts }
    Rails.logger.info("consult #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
