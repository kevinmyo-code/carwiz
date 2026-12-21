class AuthenticatorData < Data.define(:bytes, :app_id_digest, :counter, :environment, :credential_id, :extensions)
  LAYOUT = "a32 x N a16 n"
  HEADER_BYTES = 55
  PRODUCTION = "production"
  DEVELOPMENT = "development"
  ENVIRONMENTS = { "appattest#{"\0" * 7}".b => PRODUCTION, "appattestdevelop".b => DEVELOPMENT }.freeze
  CATEGORY = "apple_validation_category_01"
  CATEGORY_BYTES = 4
  TESTFLIGHT = 2
  APP_STORE = 4
  BUNDLE_VERSION = "apple_bundle_version_01"
  VERSION = /\A[0-9A-Za-z.+_-]{1,40}\z/

  def self.parse(bytes)
    app_id_digest, counter, aaguid, credential_bytes = bytes.unpack(LAYOUT)
    credential_id = bytes.byteslice(HEADER_BYTES, credential_bytes)
    tail = bytes.byteslice((HEADER_BYTES + credential_bytes)..).to_s
    new(bytes:, app_id_digest:, counter:, environment: ENVIRONMENTS.fetch(aaguid), credential_id:, extensions: extensions(tail))
  end

  def self.extensions(tail)
    unpacker = CBOR::Unpacker.new
    unpacker.feed(tail)
    unpacker.skip
    found = unpacker.read
    found.is_a?(Hash) ? found : {}
  rescue StandardError
    {}
  end

  def evidence = { environment:, validation_category:, bundle_version: }.compact

  def store_build? = [ nil, TESTFLIGHT, APP_STORE ].include?(validation_category)

  private

  def validation_category
    value = extensions[CATEGORY]
    value.unpack1("L<") if value.is_a?(String) && value.bytesize == CATEGORY_BYTES
  end

  def bundle_version
    value = extensions[BUNDLE_VERSION]
    value if value.is_a?(String) && value.valid_encoding? && value.match?(VERSION)
  end
end
