require "test_helper"

class AnthropicPhoneSignInTest < ActiveSupport::TestCase
  KEY = OpenSSL::PKey::EC.generate("prime256v1")
  WHOLE = { organization_id: "6b1f0c1e-52a4-4c0b-9a55-0d6f6c1f3a7e", federation_rule_id: "fdrl_01Test", private_key: KEY.private_to_pem }.freeze

  test "the sign-in is off when the secret is blank" do
    [ nil, "", " \n" ].each { assert_nil AnthropicPhoneSignIn.parse(it) }
  end

  test "a whole secret gives the organization, the rule, and the key" do
    [ KEY.private_to_pem, KEY.to_pem ].each do |private_key|
      sign_in = AnthropicPhoneSignIn.parse(WHOLE.merge(private_key:).to_json)

      assert_equal WHOLE.values_at(:organization_id, :federation_rule_id), [ sign_in.organization_id, sign_in.federation_rule_id ]
      assert_equal KEY.private_key, sign_in.private_key.private_key
    end
  end

  test "a secret that is not a JSON object is refused" do
    [ "value-sentinel", "{", "[]", "5", "null", %("value-sentinel"), KEY.private_to_pem ].each { assert_refused(it) }
  end

  test "a missing, empty, or malformed field is refused" do
    {
      organization_id: [ "org-sentinel", "#{WHOLE[:organization_id]}\n", 7 ],
      federation_rule_id: [ "rule-sentinel", "fdrl_", [ "fdrl_01Test" ] ],
      private_key: [ "key-sentinel", KEY.private_to_pem.lines.first(2).join, KEY.public_to_pem, OpenSSL::PKey::EC.generate("secp384r1").private_to_pem, OpenSSL::PKey::RSA.generate(2048).private_to_pem, 7 ]
    }.each do |field, malformed|
      assert_refused(WHOLE.except(field).to_json)
      [ nil, "", *malformed ].each { assert_refused(WHOLE.merge(field => it).to_json) }
    end
  end

  private

  def assert_refused(value)
    error = assert_raises(ArgumentError, value) { AnthropicPhoneSignIn.parse(value) }

    assert_nil error.cause
    %w[ANTHROPIC_PHONE_SIGN_IN organization_id federation_rule_id private_key].each { assert_includes error.message, it }
    [ "sentinel", "BEGIN", KEY.private_to_pem.lines[1].strip, WHOLE[:organization_id], WHOLE[:federation_rule_id] ].each { refute_includes error.message, it }
  end
end
