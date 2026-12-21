class AppAttestAuthority
  attr_reader :root, :intermediate

  def initialize
    @root_key, @intermediate_key = 2.times.map { OpenSSL::PKey::EC.generate("secp384r1") }
    @root = certificate("Test Root", @root_key, issuer: "Test Root", signer: @root_key, ca: true, valid_for: 1000.days)
    @intermediate = certificate("Test Intermediate", @intermediate_key, issuer: "Test Root", signer: @root_key, ca: true, valid_for: 1000.days)
  end

  def leaf(key, extensions:) = certificate("Test Leaf", key, issuer: "Test Intermediate", signer: @intermediate_key, ca: false, valid_for: 3.days, extensions:)

  private

  def certificate(name, key, issuer:, signer:, ca:, valid_for:, extensions: [])
    OpenSSL::X509::Certificate.new.tap do |made|
      made.version = 2
      made.serial = SecureRandom.random_number(2**64)
      made.subject = OpenSSL::X509::Name.new([ [ "CN", name ] ])
      made.issuer = OpenSSL::X509::Name.new([ [ "CN", issuer ] ])
      made.not_before = Time.now - 1.day
      made.not_after = Time.now + valid_for
      made.public_key = key
      made.extensions = [ OpenSSL::X509::ExtensionFactory.new.create_extension("basicConstraints", ca ? "CA:TRUE" : "CA:FALSE", true), *extensions ]
      made.sign(signer, "SHA256")
    end
  end
end
