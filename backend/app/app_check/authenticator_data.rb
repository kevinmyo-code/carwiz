class AuthenticatorData < Data.define(:bytes, :app_id_digest, :counter, :environment, :credential_id, :extensions)
  LAYOUT = "a32 x N a16 n"
  HEADER_BYTES = 55
  PRODUCTION = "production"
  DEVELOPMENT = "development"
  ENVIRONMENTS = { "appattest#{"\0" * 7}".b => PRODUCTION, "appattestdevelop".b => DEVELOPMENT }.freeze
  VALIDATION_CATEGORY = "apple_validation_category_01"
  VALIDATION_CATEGORY_BYTES = 4
  STORE_CATEGORIES = { testflight: 2, app_store: 4 }.freeze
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

  def from_outside_the_stores? = !validation_category.nil? && !STORE_CATEGORIES.value?(validation_category)

  private

  def validation_category
    value = extensions[VALIDATION_CATEGORY]
    value.unpack1("L<") if value.is_a?(String) && value.bytesize == VALIDATION_CATEGORY_BYTES
  end

  def bundle_version
    value = extensions[BUNDLE_VERSION]
    value if value.is_a?(String) && value.valid_encoding? && value.match?(VERSION)
  end
end
