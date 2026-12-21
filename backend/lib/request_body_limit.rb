class RequestBodyLimit
  BODY_BYTES = 4_000_000

  def initialize(app)
    @app = app
  end

  def call(env)
    return @app.call(env) if env["CONTENT_LENGTH"].to_i <= BODY_BYTES
    [ 413, { "content-type" => "application/json" }, [ { error: "request body is larger than #{BODY_BYTES} bytes" }.to_json ] ]
  end
end
