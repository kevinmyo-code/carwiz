module SyncRateLimit
  extend ActiveSupport::Concern

  PER_INSTALL_PER_HOUR = 600
  BYTES_PER_USER_PER_HOUR = 60_000_000

  included do
    rate_limit to: PER_INSTALL_PER_HOUR, within: 1.hour, scope: "sync", store: AddressRateLimit::STORE, by: -> { install.id },
      with: -> { refuse(:too_many_requests, :too_many_sync_requests) }
  end

  private

  def upload_allowed?(bytes)
    AddressRateLimit::STORE.increment("sync-bytes:#{user.id}", bytes, expires_in: 1.hour) <= BYTES_PER_USER_PER_HOUR
  end
end
