module SyncKeySecret
  FORMAT = /\A\h{64}\z/

  def self.parse(value)
    return nil if value.to_s.empty?
    raise ArgumentError, "SYNC_KEY_SECRET must be 64 hex characters when set" unless value.b.match?(FORMAT)
    [ value ].pack("H*")
  end
end
