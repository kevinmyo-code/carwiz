module VinHash
  KEY_LENGTH = 64
  CHARACTER = "[A-HJ-NPR-Z0-9]"
  FORMAT = /\A#{CHARACTER}{17}\z/
  IN_TEXT = /(?<![A-Za-z0-9.])(?=[0-9]*[A-HJ-NPR-Z])#{CHARACTER}{17}(?![A-Za-z0-9])/i

  def self.key(value)
    raise ArgumentError, "VIN_HASH_KEY must be at least #{KEY_LENGTH} characters" if value.to_s.length < KEY_LENGTH
    value
  end

  def self.of(vin, key:) = vin && OpenSSL::HMAC.hexdigest("SHA256", key, vin)

  def self.in_text?(value) = value.match?(IN_TEXT)
end
