module VinHash
  KEY_LENGTH = 64
  CHARACTER = "[A-HJ-NPR-Z0-9]"
  FORMAT = /\A#{CHARACTER}{17}\z/
  IN_TEXT = /(?<![A-Za-z0-9.])(?=[0-9]*[A-HJ-NPR-Z])#{CHARACTER}{17}(?![A-Za-z0-9])/i
  WORD = "[A-Za-z]{4,17}(?![A-Za-z0-9])"
  ANY_CASE = "[A-HJ-NPR-Za-hj-npr-z0-9]"
  GAP = "(?:[ -](?!#{WORD}))?"
  SPLIT_IN_TEXT = /
    (?<![A-Za-z0-9.])(?!#{WORD})
    (?=(?:[0-9][ -]?){0,12}[A-Za-z])
    #{ANY_CASE}(?:#{GAP}#{ANY_CASE}){12}(?:#{GAP}[0-9]){4}
    (?![A-Za-z0-9])
  /x

  def self.key(value)
    raise ArgumentError, "VIN_HASH_KEY must be at least #{KEY_LENGTH} characters" if value.to_s.length < KEY_LENGTH
    value
  end

  def self.of(vin, key:) = vin && OpenSSL::HMAC.hexdigest("SHA256", key, vin)

  def self.in_text?(value)
    spaced = value.squish
    spaced.match?(IN_TEXT) || spaced.match?(SPLIT_IN_TEXT)
  end
end
