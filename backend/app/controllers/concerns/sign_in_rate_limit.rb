module SignInRateLimit
  extend ActiveSupport::Concern
  include InstallRateLimit

  included { rate_limit_by_install_and_address error: "too_many_sign_in_requests" }
end
