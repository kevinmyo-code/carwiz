class NeonConsult
  MODEL = "gemini-4-neon"
  PATH = "/v1beta/models/#{MODEL}:generateContent".freeze
  THINKING_LEVEL = "low"
  MAX_OUTPUT_TOKENS = 8_192
  ANSWERED = "STOP"
  INSTRUCTION = "You are a master automotive technician advising a car owner through a voice assistant. " \
    "You get the car's facts as read from its OBD2 port. Reason over all of them together. " \
    "Answer in at most five short spoken sentences: the most likely cause, how sure you are, " \
    "what to check first and what it costs roughly, and whether it is safe to keep driving. " \
    "No lists, no markdown."

  NoAnswer = Class.new(StandardError)

  def initialize(upstream = GeminiUpstream.shared)
    @upstream = upstream
  end

  def answer(prompt)
    stream = @upstream.stream(PATH, body(prompt).to_json, RelayTiming.new(:consult))
    reply = nil
    begin
      raw = +""
      stream.each { raw << it }
      raise NoAnswer, "gemini answered #{stream.status}" unless stream.status == 200
      reply = JSON.parse(raw)
    ensure
      stream.close(**GeminiUsage.fields(reply))
    end
    text_of(reply)
  rescue JSON::ParserError
    raise NoAnswer, "gemini answered with unreadable JSON"
  end

  private

  def body(prompt)
    {
      systemInstruction: { parts: [ { text: INSTRUCTION } ] },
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
