class TesterRequestsController < ActionController::API
  include AddressRateLimit

  SITE = "https://otto.kevinwin.dev"
  REQUESTS_PER_HOUR = 10

  before_action { response.set_header("Access-Control-Allow-Origin", SITE) }
  rate_limit_by_address to: REQUESTS_PER_HOUR, within: 1.hour
  rescue_from(TesterRequestForm::Invalid) { refuse(it.message, :bad_request) }

  def create
    return refuse("the request is too long", :content_too_large) if request.raw_post.bytesize > TesterRequestForm::BODY_BYTES
    answers = TesterRequestForm.parse(JsonBody.parse(request.raw_post))
    return refuse("the list is full", :service_unavailable) unless TesterRequest.keep(answers)
    logger.info("tester_request outcome=saved phone=#{answers.fetch(:phone)} status=201")
    render json: { saved: true }, status: :created
  end

  private

  def refuse(error, status)
    logger.info("tester_request outcome=refused why=#{error.inspect} status=#{Rack::Utils.status_code(status)}")
    render json: { saved: false, error: }, status:
  end
end
