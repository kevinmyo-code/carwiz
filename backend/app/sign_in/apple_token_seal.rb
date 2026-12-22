module AppleTokenSeal
  PURPOSE = "apple_refresh_token"
  DoesNotOpen = Class.new(StandardError)

  module_function

  def seal(token) = cipher.encrypt_and_sign(token, purpose: PURPOSE)

  def open(sealed)
    cipher.decrypt_and_verify(sealed, purpose: PURPOSE) || raise(DoesNotOpen)
  rescue ActiveSupport::MessageEncryptor::InvalidMessage
    raise DoesNotOpen
  end

  def cipher
    key = Rails.application.key_generator.generate_key(PURPOSE, 32)
    ActiveSupport::MessageEncryptor.new(key, cipher: "aes-256-gcm", serializer: ActiveSupport::MessageEncryptor::NullSerializer)
  end
end
