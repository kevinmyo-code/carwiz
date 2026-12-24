require "net/http"

class OpusConsult
  MODEL = "claude-opus-5-6"
  PATH = "/v1/messages"
  VERSION = "2026-10-21"
  BETA = "server-side-fallback-2026-07-01"
  EFFORT = "low"
  FALLBACKS = "default"
  MAX_TOKENS = 8_192
  ANSWERED = "end_turn"
  PAUSED = "pause_turn"
  OPEN_TIMEOUT_S = 5
  READ_TIMEOUT_S = 30
  READ_WITH_TALK_TIMEOUT_S = 45
  USAGE = { input_tokens: "input_tokens", output_tokens: "output_tokens", cache_read_tokens: "cache_read_input_tokens" }.freeze

  NoAnswer = Class.new(StandardError)
  Refused = Class.new(NoAnswer)
  SearchOff = Class.new(Refused)
  Unconfigured = Class.new(Refused)

  def self.from_config(config = Rails.configuration.x)
    raise Unconfigured, "ANTHROPIC_CONSULT_API_KEY is not set" if config.anthropic_consult_api_key.blank?
    new(url: config.anthropic_url, api_key: config.anthropic_consult_api_key)
  end

  def initialize(url:, api_key:)
    @uri = URI("#{url}#{PATH}")
    @headers = { "content-type" => "application/json", "x-api-key" => api_key, "anthropic-version" => VERSION, "anthropic-beta" => BETA }
  end

  def answer(ask, deadline)
    messages = [ { role: "user", content: ask.prompt } ]
    reply = first_reply(ask, messages, deadline)
    reply = continued(reply, ask, messages, deadline) if ask.talk && reply["stop_reason"] == PAUSED
    answer_in(reply)
  end

  private

  def first_reply(ask, messages, deadline)
    reply_to(ask, messages, deadline)
  rescue SearchOff
    raise unless deadline.left_s > OPEN_TIMEOUT_S
    reply_to(ask, messages, deadline, search: false)
  end

  def reply_to(ask, messages, deadline, search: ask.talk.present?)
    started = now
    response = post(request_body(ask, messages, search:), deadline, longest_read_s: ask.talk ? READ_WITH_TALK_TIMEOUT_S : READ_TIMEOUT_S)
    reply = parsed(response.body)
    log(started, response.code, model: answered_by(reply), **usage(reply))
    AccountStopFiling.report(AccountStopNotice::ANTHROPIC_CREDITS) if AnthropicBilling.refused?(response.code.to_i, reply)
    raise SearchOff, "anthropic refused the web search" if search && WebSearch.off?(response.code.to_i, reply)
    raise Refused, "anthropic answered #{response.code}" unless response.code.to_i == 200
    raise NoAnswer, "anthropic answered something that is not a JSON object" unless reply.is_a?(Hash)
    reply
  rescue Net::HTTPBadResponse => e
    log(started, "none", failed: e.class.name)
    raise NoAnswer, "anthropic answered with a response that is not HTTP"
  rescue *VendorHttp::UPSTREAM_DOWN => e
    log(started, "none", failed: e.class.name)
    raise
  end

  def continued(paused, ask, messages, deadline)
    raise NoAnswer, "the answer paused with no time left" unless deadline.left_s > OPEN_TIMEOUT_S
    rest = reply_to(ask, [ *messages, { role: "assistant", content: paused["content"] } ], deadline)
    rest.merge("content" => blocks(paused) + blocks(rest))
  rescue Refused, *VendorHttp::NEVER_CONNECTED => e
    raise NoAnswer, "the rest of a paused answer failed with #{e.class.name}"
  end

  def request_body(ask, messages, search:)
    {
      model: MODEL,
      max_tokens: MAX_TOKENS,
      system: ask.talk && !search ? "#{ask.instruction} #{WebSearch::WITHOUT}" : ask.instruction,
      messages:,
      output_config: { effort: EFFORT },
      fallbacks: FALLBACKS,
      tools: ([ WebSearch::TOOL ] if search)
    }.compact.to_json
  end

  def post(body, deadline, longest_read_s:)
    request = Net::HTTP::Post.new(@uri, @headers)
    request.body = body
    Net::HTTP.start(@uri.host, @uri.port, use_ssl: @uri.scheme == "https", open_timeout: OPEN_TIMEOUT_S) do |http|
      http.read_timeout = deadline.read_timeout_s(longest_read_s)
      http.request(request)
    end
  end

  def parsed(body)
    JSON.parse(body.to_s)
  rescue JSON::ParserError
    nil
  end

  def answered_by(reply) = (reply["model"] if reply.is_a?(Hash)) || MODEL

  def usage(reply)
    counts = reply["usage"] if reply.is_a?(Hash)
    return [ *USAGE.keys, :searches ].index_with("none") unless counts.is_a?(Hash)
    { **USAGE.transform_values { Integer(counts.fetch(it, 0), exception: false) || 0 }, searches: WebSearch.searches(counts) }
  end

  def answer_in(reply)
    stop = reply["stop_reason"]
    spoken = WebSearch.after_last_search(blocks(reply)).select { it["type"] == "text" && it["text"].is_a?(String) }
    text = spoken.pluck("text").join.strip
    raise NoAnswer, "stop_reason=#{stop} with #{text.empty? ? "no" : "a cut off"} answer" if text.empty? || stop != ANSWERED
    ConsultAnswer.new(text:, sources: WebSearch.sources(spoken))
  end

  def blocks(reply) = reply["content"].is_a?(Array) ? reply["content"].grep(Hash) : []

  def log(started, status, **facts)
    fields = { model: MODEL, status:, total_ms: (now - started).round, **facts }
    Rails.logger.info("anthropic_consult #{fields.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC, :float_millisecond)
end
