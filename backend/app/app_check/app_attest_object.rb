class AppAttestObject < Data.define(:leaf, :intermediate, :signed_nonce, :key_digest, :authenticator)
  FORMAT = "apple-appattest"
  NONCE_OID = "1.2.840.113635.100.8.2"
  DER_SEQUENCE = "\x30".b

  Unreadable = Class.new(StandardError)

  def self.parse(bytes)
    fields = CBOR.decode(bytes)
    raise Unreadable, "unknown_format" unless fields["fmt"] == FORMAT
    leaf, intermediate, *others = fields["attStmt"]["x5c"].map { certificate(it) }
    raise Unreadable, "not_two_certificates" unless intermediate && others.empty?
    new(leaf:, intermediate:, signed_nonce: signed_nonce(leaf), key_digest: key_digest(leaf), authenticator: AuthenticatorData.parse(fields["authData"].b))
  rescue Unreadable
    raise
  rescue StandardError => e
    raise Unreadable, e.class.name
  end

  def self.certificate(der)
    raise Unreadable, "certificate_not_der" unless der.start_with?(DER_SEQUENCE)
    OpenSSL::X509::Certificate.new(der)
  end

  def self.signed_nonce(leaf)
    extension = leaf.extensions.find { it.oid == NONCE_OID }
    extension && OpenSSL::ASN1.decode(extension.value_der).value.sole.value.sole.value
  end

  def self.key_digest(leaf) = OpenSSL::Digest::SHA256.digest(leaf.public_key.public_key.to_octet_string(:uncompressed))

  def issued_by?(root, at)
    store = OpenSSL::X509::Store.new
    store.add_cert(root)
    store.time = at
    store.verify(leaf, [ intermediate ])
  end
end
