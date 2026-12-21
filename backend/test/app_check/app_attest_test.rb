require "test_helper"

class AppAttestTest < ActiveSupport::TestCase
  APPLE_ROOT = Rails.configuration.x.app_attest_root
  SAMPLE = Base64.decode64(Rails.root.join("test/fixtures/files/app_attest/apple_sample_attestation.b64").read)
  SAMPLE_KEY_ID = Base64.strict_decode64("zgSY9YSD+7TaDXssY6WlOPVS1K3Lmk+pFhlcSWE+ZV0=")
  SAMPLE_APP_ID = "1234567890.com.example.myapp".freeze
  SAMPLE_NONCE = "example_server_challenge".b.freeze
  SAMPLE_DAY = Time.utc(2026, 4, 21)
  NONCE = OpenSSL::Digest::SHA256.digest("a challenge")
  TEST_APPLE = AppCheckFlow::APPLE

  def judge_sample(app_id: SAMPLE_APP_ID, object: SAMPLE, key_id: SAMPLE_KEY_ID, nonce: SAMPLE_NONCE, at: SAMPLE_DAY)
    AppAttest.new(app_id:, root: APPLE_ROOT).judge(AppCheckClaim::Attestation.new(key_id:, object:), nonce:, at:)
  end

  def judge(authority: TEST_APPLE, key_id: nil, nonce: NONCE, **broken)
    phone = AppAttestPhone.new(authority, app_id: "TEAM.app")
    judge_object(phone.attest(NONCE, **broken), key_id: key_id || phone.key_id, nonce:)
  end

  def judge_object(object, key_id: "k".b * 32, nonce: NONCE)
    AppAttest.new(app_id: "TEAM.app", root: TEST_APPLE.root).judge(AppCheckClaim::Attestation.new(key_id:, object:), nonce:)
  end

  test "Apple's root certificate is the published one" do
    assert_equal "1cb9823ba28ba6ad2d33a006941de2ae4f513ef1d4e831b9f7e0fa7b6242c932", OpenSSL::Digest::SHA256.hexdigest(APPLE_ROOT.to_der)
  end

  test "Apple's own sample passes against Apple's root in all but the store, because it came from none" do
    verdict = judge_sample

    assert_equal [ :failed, %w[not_a_store_build] ], [ verdict.outcome, verdict.reasons ]
    assert_equal({ environment: "production", validation_category: 1, bundle_version: "1" }, verdict.evidence)
  end

  test "Apple's sample fails at a later date, for another app, another nonce, or another key id" do
    {
      { at: Time.utc(2026, 4, 24) } => %w[untrusted_certificate],
      { app_id: "1234567890.com.example.other" } => %w[wrong_app],
      { nonce: "another_challenge".b } => %w[wrong_nonce],
      { key_id: "k".b * 32 } => %w[wrong_key wrong_credential]
    }.each do |change, reasons|
      assert_equal reasons, judge_sample(**change).reasons - %w[not_a_store_build], change.keys.inspect
    end
  end

  test "each broken part of a genuine attestation fails for its own reason" do
    stranger = AppAttestAuthority.new
    {
      { authority: stranger } => %w[untrusted_certificate],
      { nonce: "n".b * 32 } => %w[wrong_nonce],
      { leaf_extensions: [] } => %w[wrong_nonce],
      { leaf_key: OpenSSL::PKey::EC.generate("prime256v1") } => %w[wrong_key],
      { app_id: "TEAM.other" } => %w[wrong_app],
      { counter: 1 } => %w[counter_not_zero],
      { aaguid: "appattestdevelop" } => %w[development_build],
      { credential_id: "c".b * 32 } => %w[wrong_credential],
      { credential_id: "c".b * 16 } => %w[wrong_credential],
      { counter: 1, app_id: "TEAM.other" } => %w[wrong_app counter_not_zero]
    }.each do |change, reasons|
      verdict = judge(**change)

      assert_equal [ :failed, reasons ], [ verdict.outcome, verdict.reasons ], change.keys.inspect
    end
  end

  test "only a build that iOS launched as TestFlight's or the App Store's passes" do
    phone = AppAttestPhone.new(TEST_APPLE, app_id: "TEAM.app")

    passed = (0..10).select do |category|
      verdict = judge_object(phone.attest(NONCE, tail: phone.cose_key + { "apple_validation_category_01" => [ category ].pack("L<") }.to_cbor), key_id: phone.key_id)
      assert_includes [ [], %w[not_a_store_build] ], verdict.reasons
      verdict.outcome == :passed
    end

    assert_equal [ 2, 4 ], passed
  end

  test "a leaf that a genuine leaf signed is not trusted" do
    leaf_key = OpenSSL::PKey::EC.generate("prime256v1")
    genuine_leaf = TEST_APPLE.leaf(leaf_key, extensions: [])
    forger = AppAttestAuthority.new
    forger.instance_variable_set(:@intermediate_key, leaf_key)
    forger.instance_variable_set(:@intermediate, genuine_leaf)

    assert_includes judge(authority: forger).reasons, "untrusted_certificate"
  end

  test "what does not parse is failed as unreadable" do
    phone = AppAttestPhone.new(TEST_APPLE, app_id: "TEAM.app")
    genuine = phone.attest(NONCE)
    rsa = OpenSSL::PKey::RSA.new(2048)
    {
      "empty" => "",
      "truncated" => genuine.byteslice(0, genuine.bytesize / 2),
      "trailing junk" => genuine + "junk",
      "not CBOR" => "\xFF\xFF".b,
      "a CBOR number" => 7.to_cbor,
      "no statement" => { fmt: "apple-appattest" }.to_cbor,
      "another format" => phone.attest(NONCE, format: "packed"),
      "no certificates" => phone.attest(NONCE, chain: []),
      "one certificate" => phone.attest(NONCE, chain: [ TEST_APPLE.intermediate.to_der ]),
      "three certificates" => phone.attest(NONCE, chain: [ TEST_APPLE.intermediate.to_der ] * 3),
      "certificates that are PEM" => phone.attest(NONCE, chain: [ TEST_APPLE.intermediate.to_pem ] * 2),
      "certificates that are not certificates" => phone.attest(NONCE, chain: [ "0junk", "0junk" ]),
      "an RSA leaf" => phone.attest(NONCE, leaf_key: rsa),
      "a nonce extension that is not DER" => phone.attest(NONCE, leaf_extensions: [ OpenSSL::X509::Extension.new(AppAttestPhone::NONCE_OID, "junk", false) ]),
      "an unknown environment" => phone.attest(NONCE, aaguid: "somewhere-else!!"),
      "short authenticator data" => CBOR.decode(genuine).merge("authData" => "short".b).to_cbor
    }.each do |name, object|
      verdict = judge_object(object, key_id: phone.key_id)

      assert_equal [ :failed, %w[attestation_unreadable] ], [ verdict.outcome, verdict.reasons ], name
    end
  end

  test "a change to any byte of the authenticator data fails" do
    phone = AppAttestPhone.new(TEST_APPLE, app_id: "TEAM.app")
    genuine = phone.attest(NONCE)
    assert_equal :passed, judge_object(genuine, key_id: phone.key_id).outcome

    (1..CBOR.decode(genuine)["authData"].bytesize).each do |from_end|
      damaged = genuine.dup.tap { it.setbyte(-from_end, it.getbyte(-from_end) ^ 1) }

      assert_equal :failed, judge_object(damaged, key_id: phone.key_id).outcome, "#{from_end} bytes from the end"
    end
  end

  test "random damage anywhere in an attestation is judged and never raises" do
    phone = AppAttestPhone.new(TEST_APPLE, app_id: "TEAM.app")
    genuine = phone.attest(NONCE)
    random = Random.new(1)

    outcomes = 1_000.times.map { judge_object(genuine.dup.tap { it.setbyte(random.rand(it.bytesize), random.rand(256)) }, key_id: phone.key_id).outcome }

    assert_empty outcomes - %i[passed failed]
    assert_includes outcomes, :failed
  end

  test "the evidence names the environment, the store, and the build, and leaves out what is missing or odd" do
    phone = AppAttestPhone.new(TEST_APPLE, app_id: "TEAM.app")
    {
      phone.cose_key + AppAttestPhone::TESTFLIGHT.to_cbor => { environment: "production", validation_category: 2, bundle_version: "42" },
      phone.cose_key + { "apple_validation_category_01" => [ 4 ].pack("L<") }.to_cbor => { environment: "production", validation_category: 4 },
      phone.cose_key + { "apple_validation_category_01" => "22222".b, "apple_bundle_version_01" => "a\0b" }.to_cbor => { environment: "production" },
      phone.cose_key + { "apple_bundle_version_01" => "9" * 41 }.to_cbor => { environment: "production" },
      phone.cose_key + 7.to_cbor => { environment: "production" },
      phone.cose_key => { environment: "production" },
      phone.cose_key + "\xFF\xFF".b => { environment: "production" },
      "" => { environment: "production" }
    }.each do |tail, evidence|
      verdict = judge_object(phone.attest(NONCE, tail:), key_id: phone.key_id)

      assert_equal [ :passed, evidence ], [ verdict.outcome, verdict.evidence ], tail.inspect
    end
  end
end
