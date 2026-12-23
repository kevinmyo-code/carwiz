require "openssl"

module P256PrivateKey
  def self.read(pem)
    key = OpenSSL::PKey::EC.new(pem.to_s, "")
    raise OpenSSL::PKey::ECError unless key.private? && key.group.curve_name == "prime256v1"
    key
  end
end
