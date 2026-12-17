module GeminiAllowlist
  STREAM_LEGS = {
    "gemini-3.5-flash-lite" => :model,
    "gemini-3.8-flash-lite-tts" => :speech,
    "gemini-3.8-flash-tts" => :speech
  }.freeze
  LIVE_MODELS = ["gemini-transcribe-live-1", "gemini-3.5-transcribe-live"].freeze
  STREAM_PATH = %r{\A/v1beta/models/(?<model>[\w.\-]+):streamGenerateContent\z}
  LIVE_PATH = "/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

  module_function

  def stream_leg(path)
    STREAM_LEGS[STREAM_PATH.match(path)&.[](:model)]
  end

  def live_setup?(message)
    setup = JSON.parse(message)
    setup.is_a?(Hash) && setup["setup"].is_a?(Hash) && LIVE_MODELS.any? { |model| setup["setup"]["model"] == "models/#{model}" }
  rescue JSON::ParserError
    false
  end
end
