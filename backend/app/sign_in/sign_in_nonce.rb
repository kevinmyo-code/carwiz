module SignInNonce
  BYTES = 32
  VALID_FOR = 10.minutes

  module_function

  def issue = SecureRandom.urlsafe_base64(BYTES)

  def digest(nonce) = OpenSSL::Digest::SHA256.hexdigest(nonce)
end
