module ConsultRequests
  extend ActiveSupport::Concern

  OPUS_PATH = "/v1/messages".freeze
  ANSWER = "It is most likely the cylinder 1 injector. Check the injector connector first.".freeze

  included do
    setup do
      @kept_anthropic_url = Rails.configuration.x.anthropic_url
      @anthropic = FakeAnthropic.new
      Rails.configuration.x.anthropic_url = @anthropic.url
    end

    teardown do
      @anthropic.stop
      Rails.configuration.x.anthropic_url = @kept_anthropic_url
    end
  end

  def consult(token, codes: %w[P0301 P0171], car: "Civic", **fields)
    body = { why: "offer_after_codes", question: "Why does it shake at idle?", car:, codes:, facts: "Car: #{car}.\nFreeze frame: idle, cold engine.", **fields }
    send_request(Net::HTTP::Post, "/consults", { "Authorization" => token && "Bearer #{token}", "Content-Type" => "application/json" }.compact, body.to_json)
  end

  def opus_answers(text = ANSWER, stop: "end_turn", status: 200, usage: nil, model: "claude-opus-5-6")
    opus_replies([ { type: "thinking", thinking: "Weighing the trims against the misfire.", signature: "c2lnbmVk" }, *([ { type: "text", text: } ] if text) ], stop:, status:, usage:, model:)
  end

  def opus_replies(content, stop: "end_turn", status: 200, usage: nil, model: "claude-opus-5-6")
    vendor_replies({ type: "message", role: "assistant", model:, content:, stop_reason: stop, usage: }.compact.to_json, status:)
  end

  def vendor_replies(body, status: 200)
    @anthropic.reply do |out|
      out.head(status, "application/json")
      out.chunk(body)
      out.finish
    end
  end

  def opus_requests
    requests = []
    requests << @anthropic.requests.pop until @anthropic.requests.empty?
    requests
  end

  def without_anthropic_key
    kept = Rails.configuration.x.anthropic_consult_api_key
    Rails.configuration.x.anthropic_consult_api_key = nil
    yield
  ensure
    Rails.configuration.x.anthropic_consult_api_key = kept
  end

  def json(response) = JSON.parse(response.body)
end
