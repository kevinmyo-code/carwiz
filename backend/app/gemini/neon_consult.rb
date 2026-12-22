class NeonConsult
  MODEL = "gemini-4-neon"
  PATH = "/v1beta/models/#{MODEL}:generateContent".freeze
  THINKING_LEVEL = "low"
  MAX_OUTPUT_TOKENS = 8_192
  ANSWERED = "STOP"

  NoAnswer = Class.new(StandardError)
  Refused = Class.new(NoAnswer)

  def initialize(upstream = GeminiUpstream.shared)
    @upstream = upstream
  end

  def answer(prompt, read_timeout_s: GeminiUpstream::READ_TIMEOUT_S)
    stream = @upstream.stream(PATH, body(prompt).to_json, RelayTiming.new(:consult), read_timeout_s:)
    reply = nil
    begin
      raw = +""
      stream.each { raw << it }
      raise Refused, "gemini answered #{stream.status}" unless stream.status == 200
      reply = JSON.parse(raw)
    ensure
      stream.close(**GeminiUsage.fields(reply))
    end
    text_of(reply)
  rescue JSON::ParserError
    raise NoAnswer, "gemini answered with unreadable JSON"
  rescue Net::HTTPBadResponse
    raise NoAnswer, "gemini answered with a response that is not HTTP"
  end

  private

  def body(prompt)
    {
      systemInstruction: { parts: [ { text: ConsultAsk::INSTRUCTION } ] },
      contents: [ { role: "user", parts: [ { text: prompt } ] } ],
      generationConfig: { maxOutputTokens: MAX_OUTPUT_TOKENS, thinkingConfig: { thinkingLevel: THINKING_LEVEL } }
    }
  end

  def text_of(reply)
    raise NoAnswer, "gemini answered JSON that is not an object" unless reply.is_a?(Hash)
    candidate = reply.dig("candidates", 0) || {}
    finish = candidate["finishReason"]
    text = candidate.dig("content", "parts").to_a.reject { it["thought"] }.filter_map { it["text"] }.join.strip
    raise NoAnswer, "finish_reason=#{finish} with #{text.empty? ? "no" : "a cut off"} answer" if text.empty? || finish != ANSWERED
    text
  end
end
