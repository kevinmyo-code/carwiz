module SyncRateLimit
  extend ActiveSupport::Concern

  PER_INSTALL_PER_HOUR = 600

  included do
    rate_limit to: PER_INSTALL_PER_HOUR, within: 1.hour, scope: "sync", store: AddressRateLimit::STORE, by: -> { install.id },
      with: -> { refuse(:too_many_requests, :too_many_sync_requests) }
  end
end
