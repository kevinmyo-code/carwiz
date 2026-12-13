module GeminiUsage
  COUNTS = {
    prompt_tokens: "promptTokenCount",
    cached_tokens: "cachedContentTokenCount",
    output_tokens: "candidatesTokenCount",
    thought_tokens: "thoughtsTokenCount"
  }.freeze

  def self.fields(reply)
    usage = reply["usageMetadata"] if reply.is_a?(Hash)
    return COUNTS.transform_values { "none" } unless usage.is_a?(Hash)
    COUNTS.transform_values { Integer(usage.fetch(it, 0)) }
  end
end
