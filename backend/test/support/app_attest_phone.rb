class AppAttestPhone
  NONCE_OID = "1.2.840.113635.100.8.2".freeze
  PRODUCTION = "appattest\0\0\0\0\0\0\0".b.freeze
  TESTFLIGHT = { "apple_validation_category_01" => [ 2 ].pack("L<"), "apple_bundle_version_01" => "42" }.freeze

  def initialize(authority, app_id:)
    @authority = authority
    @app_id = app_id
    @key = OpenSSL::PKey::EC.generate("prime256v1")
  end

  def key_id = OpenSSL::Digest::SHA256.digest(@key.public_key.to_octet_string(:uncompressed))

  def attest(nonce, app_id: @app_id, counter: 0, aaguid: PRODUCTION, credential_id: key_id, tail: cose_key + TESTFLIGHT.to_cbor, leaf_extensions: nil, leaf_key: @key, format: "apple-appattest", chain: nil)
    auth_data = [ OpenSSL::Digest::SHA256.digest(app_id), 0x40, counter, aaguid, credential_id.bytesize ].pack("a32 C N a16 n") + credential_id + tail
    leaf = @authority.leaf(leaf_key, extensions: leaf_extensions || [ nonce_extension(OpenSSL::Digest::SHA256.digest(auth_data + nonce)) ])
    { fmt: format, attStmt: { x5c: chain || [ leaf.to_der.b, @authority.intermediate.to_der.b ], receipt: "receipt".b }, authData: auth_data }.to_cbor
  end

  def cose_key
    point = @key.public_key.to_octet_string(:uncompressed)
    { 1 => 2, 3 => -7, -1 => 1, -2 => point.byteslice(1, 32), -3 => point.byteslice(33, 32) }.to_cbor
  end

  def nonce_extension(bytes)
    octets = OpenSSL::ASN1::OctetString.new(bytes)
    der = OpenSSL::ASN1::Sequence.new([ OpenSSL::ASN1::ASN1Data.new([ octets ], 1, :CONTEXT_SPECIFIC) ]).to_der
    OpenSSL::X509::Extension.new(NONCE_OID, der, false)
  end
end
