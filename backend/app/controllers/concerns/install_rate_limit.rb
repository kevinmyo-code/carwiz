module InstallRateLimit
  extend ActiveSupport::Concern
  include AddressRateLimit

  PER_INSTALL_PER_HOUR = 20
  PER_ADDRESS_PER_HOUR = 60

  class_methods do
    def rate_limit_by_install_and_address(error:)
      refuse = -> { render json: { error: }, status: :too_many_requests }
      rate_limit to: PER_INSTALL_PER_HOUR, within: 1.hour, only: :create, name: "install", store: AddressRateLimit::STORE, by: -> { install.id }, with: refuse
      rate_limit_by_address to: PER_ADDRESS_PER_HOUR, within: 1.hour, only: :create, name: "address", with: refuse
    end
  end
end
