module SignInRateLimit
  extend ActiveSupport::Concern
  include AddressRateLimit

  PER_INSTALL_PER_HOUR = 20
  PER_ADDRESS_PER_HOUR = 60

  included do
    refuse = -> { render json: { error: "too_many_sign_in_requests" }, status: :too_many_requests }
    rate_limit to: PER_INSTALL_PER_HOUR, within: 1.hour, only: :create, name: "install", store: AddressRateLimit::STORE, by: -> { install.id }, with: refuse
    rate_limit_by_address to: PER_ADDRESS_PER_HOUR, within: 1.hour, only: :create, name: "address", with: refuse
  end
end
