module TurnId
  LIMIT = 100

  def self.valid?(value)
    value.is_a?(String) && value.length.between?(1, LIMIT) && !value.include?("\0")
  end
end
