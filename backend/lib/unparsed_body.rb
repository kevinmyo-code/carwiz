class UnparsedBody
  def initialize(app)
    @app = app
  end

  def call(env)
    ActionDispatch::Request.new(env).request_parameters = {}
    @app.call(env)
  end
end
