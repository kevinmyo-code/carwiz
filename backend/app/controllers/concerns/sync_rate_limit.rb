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
    bytes.zero? || AddressRateLimit::STORE.read(stored_bytes_key).to_i + bytes <= BYTES_PER_USER_PER_HOUR
  end

  def count_stored(bytes)
    AddressRateLimit::STORE.increment(stored_bytes_key, bytes, expires_in: 1.hour)
  end

  def stored_bytes_key = "sync-bytes:#{user.id}"
end
