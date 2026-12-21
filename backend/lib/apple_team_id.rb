module AppleTeamId
  FORMAT = /\A[A-Z0-9]{10}\z/

  def self.parse(value)
    return nil if value.blank?
    raise ArgumentError, "APPLE_TEAM_ID must be 10 characters, A to Z and 0 to 9" unless value.match?(FORMAT)
    value
  end
end
