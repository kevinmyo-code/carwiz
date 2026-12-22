class ApplicationController < ActionController::API
  include ActionController::HttpAuthentication::Token::ControllerMethods

  before_action :authenticate_install
  rescue_from(Install::Gone) { head :unauthorized }

  private

  attr_reader :install

  def authenticate_install
    @install = authenticate_with_http_token { |token| Install.authenticate(token) }
    return head :unauthorized unless install
    install.settle_device_guess
  end

  def request_body = @request_body ||= JsonBody.parse(request.raw_post)
end
