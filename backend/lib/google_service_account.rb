GoogleServiceAccount = Data.define(:client_email, :private_key_id, :private_key) do
  def self.parse(value, name:)
    return nil if value.blank?
    from(JSON.parse(value))
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError, OpenSSL::PKey::PKeyError
    raise ArgumentError, "#{name} must be the JSON key of a Google service account, with client_email, private_key_id, and private_key", cause: nil
  end

  def self.from(json)
    email, key_id, pem = json.fetch_values("client_email", "private_key_id", "private_key")
    raise TypeError unless [ email, key_id, pem ].all? { it.is_a?(String) && it.present? }
    key = OpenSSL::PKey::RSA.new(pem, "")
    raise TypeError unless key.private?
    new(client_email: email, private_key_id: key_id, private_key: key)
  end
end
