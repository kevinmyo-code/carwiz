module AppCheckEnforcedFrom
  FORMAT = /\A\d{4}-\d{2}-\d{2}\z/

  def self.parse(value, every_platform_set_up:)
    return nil if value.blank?
    raise ArgumentError, "APP_CHECK_ENFORCED_FROM must be a UTC date such as 2027-01-15" unless value.match?(FORMAT) && Date.valid_date?(*value.split("-").map(&:to_i))
    raise ArgumentError, "APP_CHECK_ENFORCED_FROM needs PLAY_INTEGRITY_SERVICE_ACCOUNT and APPLE_TEAM_ID, or every new phone of the missing kind is locked out" unless every_platform_set_up
    Date.iso8601(value)
  end
end
