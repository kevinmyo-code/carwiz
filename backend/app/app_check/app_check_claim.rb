class AppCheckClaim < Data.define(:platform, :challenge, :proof)
  CHALLENGE_CHARS = 1_024
  PROOF_CHARS = 32_768
  KEY_ID_BYTES = 32
  UNPROVEN = /\A[a-z0-9_]{1,40}\z/

  Invalid = Class.new(StandardError)

  IntegrityToken = Data.define(:token) do
    def self.parse(body) = new(token: AppCheckClaim.text(body, "integrity_token", PROOF_CHARS))
  end

  Attestation = Data.define(:key_id, :object) do
    def self.parse(body)
      key_id = AppCheckClaim.bytes(body, "key_id")
      raise Invalid, "key_id must be #{KEY_ID_BYTES} bytes" unless key_id.bytesize == KEY_ID_BYTES
      new(key_id:, object: AppCheckClaim.bytes(body, "attestation"))
    end
  end

  Unproven = Data.define(:why) do
    def self.parse(body)
      why = body["unproven"]
      raise Invalid, "unproven is not valid" unless why.is_a?(String) && why.match?(UNPROVEN)
      new(why:)
    end
  end

  PROOFS = {
    "android" => { %w[integrity_token] => IntegrityToken, %w[unproven] => Unproven },
    "ios" => { %w[attestation key_id] => Attestation, %w[unproven] => Unproven }
  }.freeze

  def self.parse(body)
    platform = body["platform"]
    shapes = PROOFS[platform]
    raise Invalid, "platform must be one of: #{PROOFS.keys.join(", ")}" unless shapes
    proof = shapes[(body.keys - %w[platform challenge]).sort]
    raise Invalid, "besides platform and challenge, #{platform} takes exactly one of: #{shapes.keys.map { it.join(" with ") }.join(", ")}" unless proof
    new(platform:, challenge: text(body, "challenge", CHALLENGE_CHARS), proof: proof.parse(body))
  end

  def self.text(body, field, chars)
    value = body[field]
    raise Invalid, "#{field} is missing or not valid" unless value.is_a?(String) && value.length.between?(1, chars)
    value
  end

  def self.bytes(body, field)
    Base64.strict_decode64(text(body, field, PROOF_CHARS))
  rescue ArgumentError
    raise Invalid, "#{field} is not standard Base64"
  end
end
