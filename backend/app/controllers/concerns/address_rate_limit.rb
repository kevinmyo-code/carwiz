module AddressRateLimit
  extend ActiveSupport::Concern

  STORE = ActiveSupport::Cache::MemoryStore.new
  IPV6_PREFIX = 64

  def self.key(address)
    ip = IPAddr.new(address)
    ip.ipv6? && !ip.ipv4_mapped? ? ip.mask(IPV6_PREFIX).to_s : ip.native.to_s
  rescue IPAddr::Error
    address.to_s
  end

  class_methods do
    def rate_limit_by_address(**) = rate_limit(**, store: STORE, by: -> { AddressRateLimit.key(request.remote_ip) })
  end
end
