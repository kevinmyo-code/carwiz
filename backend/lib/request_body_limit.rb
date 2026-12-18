class RequestBodyLimit
  BODY_BYTES = 4_000_000

  def initialize(app)
    @app = app
  end

  def call(env)
    limit = env["PATH_INFO"].start_with?("/gemini/") ? GeminiRelay::BODY_BYTES : BODY_BYTES
    return @app.call(env) if env["CONTENT_LENGTH"].to_i <= limit
    [ 413, { "content-type" => "application/json" }, [ { error: "request body is larger than #{limit} bytes" }.to_json ] ]
  end
end
