require_relative "p256_private_key"

AnthropicPhoneSignIn = Data.define(:organization_id, :federation_rule_id, :private_key) do
  def self.parse(value)
    return nil if value.blank?
    from(JSON.parse(value))
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError, OpenSSL::PKey::PKeyError
    raise ArgumentError, "ANTHROPIC_PHONE_SIGN_IN must be JSON with organization_id, a UUID, federation_rule_id, which starts with fdrl_, and private_key, a P-256 private key in PEM", cause: nil
  end

  def self.from(json)
    organization_id, federation_rule_id, pem = json.fetch_values("organization_id", "federation_rule_id", "private_key")
    raise TypeError unless self::ORGANIZATION_ID === organization_id && self::FEDERATION_RULE_ID === federation_rule_id
    new(organization_id:, federation_rule_id:, private_key: P256PrivateKey.read(pem))
  end
end

AnthropicPhoneSignIn::ORGANIZATION_ID = /\A\h{8}(-\h{4}){3}-\h{12}\z/
AnthropicPhoneSignIn::FEDERATION_RULE_ID = /\Afdrl_\S+\z/
