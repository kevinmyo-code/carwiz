class SyncKey < ApplicationRecord
  BYTES = 32
  DoesNotOpen = Class.new(StandardError)

  belongs_to :user

  def self.of(user, secret:)
    user.sync_key || user.create_sync_key!(wrapped_key: cipher(secret).encrypt_and_sign(SecureRandom.bytes(BYTES), purpose: purpose(user.id)))
  end

  def self.renew_id(id) = where(id:).update_all(id: SecureRandom.uuid)

  def self.cipher(secret)
    ActiveSupport::MessageEncryptor.new(secret, cipher: "aes-256-gcm", serializer: ActiveSupport::MessageEncryptor::NullSerializer)
  end

  def self.purpose(user_id) = "sync_key/#{user_id}"

  def unwrap(secret)
    self.class.cipher(secret).decrypt_and_verify(wrapped_key, purpose: self.class.purpose(user_id)) || raise(DoesNotOpen)
  rescue ActiveSupport::MessageEncryptor::InvalidMessage
    raise DoesNotOpen
  end
end
