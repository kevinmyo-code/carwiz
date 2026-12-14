module VinHash
  KEY_LENGTH = 64
  CHARACTER = "[A-HJ-NPR-Z0-9]"
  FORMAT = /\A#{CHARACTER}{17}\z/
  IN_TEXT = /(?<![A-Za-z0-9.])(?=[0-9]*[A-HJ-NPR-Z])#{CHARACTER}{17}(?![A-Za-z0-9])/i
  SPLIT_RUN = /(?<![A-Za-z0-9.])[A-Za-z0-9]+(?:[ -][A-Za-z0-9]+)+/
  LENGTH = 17
  DIGITS_AT_LEAST = 3

  def self.key(value)
    raise ArgumentError, "VIN_HASH_KEY must be at least #{KEY_LENGTH} characters" if value.to_s.length < KEY_LENGTH
    value
  end

  def self.of(vin, key:) = vin && OpenSSL::HMAC.hexdigest("SHA256", key, vin)

  def self.in_text?(value) = value.match?(IN_TEXT) || value.scan(SPLIT_RUN).any? { split_vin?(it.split(/[ -]/)) }

  def self.split_vin?(pieces) = pieces.each_index.any? { vin_from?(pieces, it) }

  def self.vin_from?(pieces, from)
    code = +""
    pieces.drop(from).each_with_index do |piece, joined|
      code << piece.upcase
      return joined.positive? && vin_like?(code) if code.length >= LENGTH
    end
    false
  end

  def self.vin_like?(code)
    code.length == LENGTH && code.match?(FORMAT) && code.count("0-9") >= DIGITS_AT_LEAST && code.match?(/[A-Z]/)
  end
end
