module VinHash
  KEY_LENGTH = 64
  CHARACTER = "[A-HJ-NPR-Z0-9]"
  FORMAT = /\A#{CHARACTER}{17}\z/
  IN_TEXT = /(?<![A-Za-z0-9.])(?=[0-9]*[A-HJ-NPR-Z])#{CHARACTER}{17}(?![A-Za-z0-9])/i
  SPLIT_RUN = /(?<![A-Za-z0-9.])[A-Za-z0-9]+(?:[ -][A-Za-z0-9]+)+/
  LENGTH = 17
  PIECE = /\A#{CHARACTER}+\z/i
  WORD = /\A[A-Z]{4,}\z/i
  SPLIT_CODE = /\A(?=.*[A-Z])#{CHARACTER}{13}[0-9]{4}\z/

  def self.key(value)
    raise ArgumentError, "VIN_HASH_KEY must be at least #{KEY_LENGTH} characters" if value.to_s.length < KEY_LENGTH
    value
  end

  def self.of(vin, key:) = vin && OpenSSL::HMAC.hexdigest("SHA256", key, vin)

  def self.in_text?(value) = value.match?(IN_TEXT) || value.scan(SPLIT_RUN).any? { split_vin?(it.split(/[ -]/)) }

  def self.split_vin?(pieces) = pieces.each_index.any? { joins_to_vin?(pieces.drop(it)) }

  def self.joins_to_vin?(pieces)
    code = +""
    pieces.each do |piece|
      return false unless piece?(piece)
      code << piece.upcase
      return code.match?(SPLIT_CODE) if code.length >= LENGTH
    end
    false
  end

  def self.piece?(token) = token.match?(PIECE) && !token.match?(WORD)
end
