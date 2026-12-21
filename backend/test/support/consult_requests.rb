module ConsultRequests
  extend ActiveSupport::Concern

  OPUS_PATH = "/model/us.anthropic.claude-opus-5-5/converse".freeze
  ANSWER = "It is most likely the cylinder 1 injector. Check the injector connector first.".freeze

  included do
    setup do
      @kept_runtime_url = Rails.configuration.x.bedrock_runtime_url
      Rails.configuration.x.bedrock_runtime_url = @gemini.url
    end

    teardown { Rails.configuration.x.bedrock_runtime_url = @kept_runtime_url }
  end

  def consult(token, codes: %w[P0301 P0171], car: "Civic", **fields)
    body = { why: "offer_after_codes", question: "Why does it shake at idle?", car:, codes:, facts: "Car: #{car}.\nFreeze frame: idle, cold engine.", **fields }
    send_request(Net::HTTP::Post, "/consults", { "Authorization" => token && "Bearer #{token}", "Content-Type" => "application/json" }.compact, body.to_json)
  end

  def opus_answers(text = ANSWER, stop: "end_turn", status: 200, usage: nil)
    content = [ { reasoningContent: { reasoningText: { text: "Weighing the trims against the misfire.", signature: "c2lnbmVk" } } }, *([ { text: } ] if text) ]
    bedrock_replies({ output: { message: { role: "assistant", content: } }, stopReason: stop, usage: }.compact.to_json, status:)
  end

  def bedrock_replies(body, status: 200)
    @gemini.reply do |out|
      out.head(status, "application/json")
      out.chunk(body)
      out.finish
    end
  end

  def opus_requests
    requests = []
    requests << @gemini.requests.pop until @gemini.requests.empty?
    requests
  end

  def signed_again(request)
    signer = Aws::Sigv4::Signer.new(service: "bedrock", region: "us-east-2", access_key_id: "AKIDCONSULTEXAMPLE", secret_access_key: "test-bedrock-consult-secret")
    headers = request.headers.slice("content-type", "x-amz-date", "x-amz-content-sha256")
    signer.sign_request(http_method: request.method, url: "#{@gemini.url}#{request.target}", headers:, body: request.body).headers["authorization"]
  end

  def without_bedrock_secret
    kept = Rails.configuration.x.bedrock_consult_secret_access_key
    Rails.configuration.x.bedrock_consult_secret_access_key = nil
    yield
  ensure
    Rails.configuration.x.bedrock_consult_secret_access_key = kept
  end

  def json(response) = JSON.parse(response.body)
end
