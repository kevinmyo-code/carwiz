require "net/http"

class OpusConsult
  MODEL = "us.anthropic.claude-opus-5-5"
  EFFORT = "low"
  MAX_TOKENS = 8_192
  ANSWERED = "end_turn"
  SERVICE = "bedrock"
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 50
  USAGE = { input_tokens: "inputTokens", output_tokens: "outputTokens", cache_read_tokens: "cacheReadInputTokens" }.freeze
  INSTRUCTION = "You are a master automotive technician advising a car owner through a voice assistant. " \
    "You get the car's facts as read from its OBD2 port. Reason over all of them together. " \
    "Answer in at most five short spoken sentences: the most likely cause, how sure you are, " \
    "what to check first and what it costs roughly, and whether it is safe to keep driving. " \
    "No lists, no markdown."

  SECRETS = %i[bedrock_consult_access_key_id bedrock_consult_secret_access_key].freeze

  NoAnswer = Class.new(StandardError)
  Refused = Class.new(NoAnswer)

  def self.configured(config = Rails.configuration.x)
    return nil if SECRETS.any? { config.public_send(it).blank? }
    new(url: config.bedrock_runtime_url, region: config.bedrock_region, access_key_id: config.bedrock_consult_access_key_id, secret_access_key: config.bedrock_consult_secret_access_key)
  end

  def initialize(url:, region:, access_key_id:, secret_access_key:)
    @uri = URI("#{url}/model/#{MODEL}/converse")
    @signer = Aws::Sigv4::Signer.new(service: SERVICE, region:, access_key_id:, secret_access_key:)
  end

  def answer(prompt)
    started = now
    response = post(request_body(prompt))
    reply = parsed(response.body)
    log(started, response.code, **usage(reply))
    text_of(response.code.to_i, reply)
  rescue Net::HTTPBadResponse => e
    log(started, "none", failed: e.class.name)
    raise NoAnswer, "bedrock answered with a response that is not HTTP"
  rescue *GeminiRelay::UPSTREAM_DOWN => e
    log(started, "none", failed: e.class.name)
    raise
  end

  private

  def request_body(prompt)
    {
      system: [ { text: INSTRUCTION } ],
      messages: [ { role: "user", content: [ { text: prompt } ] } ],
      inferenceConfig: { maxTokens: MAX_TOKENS },
      additionalModelRequestFields: { output_config: { effort: EFFORT } }
    }.to_json
  end

  def post(body)
    signed = @signer.sign_request(http_method: "POST", url: @uri.to_s, headers: { "content-type" => "application/json" }, body:)
    request = Net::HTTP::Post.new(@uri, { "content-type" => "application/json", **signed.headers })
    request.body = body
    Net::HTTP.start(@uri.host, @uri.port, use_ssl: @uri.scheme == "https", open_timeout: OPEN_TIMEOUT_S, read_timeout: READ_TIMEOUT_S) { it.request(request) }
  end

  def parsed(body)
    JSON.parse(body.to_s)
  rescue JSON::ParserError
    nil
  end

  def usage(reply)
    counts = reply["usage"] if reply.is_a?(Hash)
    return USAGE.transform_values { "none" } unless counts.is_a?(Hash)
    USAGE.transform_values { Integer(counts.fetch(it, 0), exception: false) || 0 }
  end

  def text_of(status, reply)
    raise Refused, "bedrock answered #{status}" unless status == 200
    raise NoAnswer, "bedrock answered something that is not a JSON object" unless reply.is_a?(Hash)
    stop = reply["stopReason"]
    text = blocks(reply).filter_map { it["text"] if it["text"].is_a?(String) }.join.strip
    raise NoAnswer, "stop_reason=#{stop} with #{text.empty? ? "no" : "a cut off"} answer" if text.empty? || stop != ANSWERED
    text
  end

  def blocks(reply)
    content = reply.dig("output", "message", "content")
    content.is_a?(Array) ? content.grep(Hash) : []
  rescue TypeError
    []
  end

  def log(started, status, **facts)
    fields = { model: MODEL, status:, total_ms: (now - started).round, **facts }
    Rails.logger.info("bedrock_consult #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC, :float_millisecond)
end
