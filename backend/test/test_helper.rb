ENV["RAILS_ENV"] ||= "test"
require_relative "../config/environment"
require "rails/test_help"

Dir[File.join(__dir__, "support", "*.rb")].each { require it }

class ActiveSupport::TestCase
  setup do
    AddressRateLimit::STORE.clear
    JwksCache::CACHES.clear
  end
end

class ActionDispatch::IntegrationTest
  def register
    post "/installs"
    response.parsed_body.fetch("token")
  end

  def bearer(token)
    { "Authorization" => "Bearer #{token}" }
  end
end
