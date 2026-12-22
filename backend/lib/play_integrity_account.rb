PlayIntegrityAccount = Data.define(:client_email, :private_key_id, :private_key) do
  def self.parse(value)
    return nil if value.blank?
    email, key_id, pem = JSON.parse(value).fetch_values("client_email", "private_key_id", "private_key")
    raise TypeError unless [ email, key_id, pem ].all? { it.is_a?(String) && it.present? }
    key = OpenSSL::PKey::RSA.new(pem, "")
    raise TypeError unless key.private?
    new(client_email: email, private_key_id: key_id, private_key: key)
  rescue JSON::ParserError, KeyError, TypeError, NoMethodError, OpenSSL::PKey::PKeyError
    raise ArgumentError, "PLAY_INTEGRITY_SERVICE_ACCOUNT must be the JSON key of a Google service account, with client_email, private_key_id, and private_key", cause: nil
  end
end
