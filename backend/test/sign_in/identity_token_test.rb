require "test_helper"

class IdentityTokenTest < ActiveSupport::TestCase
  include IdentityTokens

  KeySource = Data.define(:by_kid) do
    def key(kid) = by_kid[kid]
  end

  NONCE = "server-issued-nonce".freeze

  setup do
    @providers = SignInProvider.table("GOOGLE_CLIENT_IDS" => "#{WEB_CLIENT},#{ANDROID_CLIENT}")
  end

  def verify(token, provider: "google", nonce: NONCE)
    IdentityToken.verify(token, provider: @providers.fetch(provider), nonce_digest: SignInNonce.digest(nonce), keys: KeySource.new({ KID => KEY.public_key }))
  end

  def google(**overrides) = claims_for("google", nonce: NONCE).merge(overrides)

  def assert_invalid(token, **)
    assert_raises(IdentityToken::Invalid) { verify(token, **) }
  end

  test "a google token signed by a listed key gives the provider and subject" do
    assert_equal IdentityToken::Identity.new(provider: "google", subject: "subject-1"), verify(signed(google))
  end

  test "an apple token signed by a listed key gives the provider and subject" do
    identity = verify(signed(claims_for("apple", nonce: NONCE, sub: "001234.abcd")), provider: "apple")

    assert_equal IdentityToken::Identity.new(provider: "apple", subject: "001234.abcd"), identity
  end

  test "google's issuer without the scheme is accepted" do
    assert_equal "subject-1", verify(signed(google(iss: "accounts.google.com"))).subject
  end

  test "a google token is refused as an apple token" do
    assert_invalid signed(google), provider: "apple"
  end

  test "a wrong issuer is refused" do
    assert_invalid signed(google(iss: "https://accounts.google.com.evil.example"))
  end

  test "an audience that is not a listed client id is refused" do
    assert_invalid signed(google(aud: "someone-elses-client.apps.googleusercontent.com"))
  end

  test "an audience list that holds a listed client id and names a listed authorized party is accepted" do
    assert_equal "subject-1", verify(signed(google(aud: [ WEB_CLIENT, "other" ], azp: ANDROID_CLIENT))).subject
  end

  test "an audience list without a listed authorized party is refused" do
    assert_invalid signed(google(aud: [ WEB_CLIENT, "other" ], azp: "other"))
    assert_invalid signed(google(aud: [ WEB_CLIENT, "other" ]))
  end

  test "an expired token is refused once the minute of leeway has passed" do
    claims = google(exp: 2.minutes.ago.to_i, iat: 1.hour.ago.to_i)

    assert_invalid signed(claims)
  end

  test "a token that expired inside the minute of leeway is accepted" do
    assert_equal "subject-1", verify(signed(google(exp: 30.seconds.ago.to_i))).subject
  end

  test "a token issued more than a minute in the future is refused" do
    assert_invalid signed(google(iat: 2.minutes.from_now.to_i))
  end

  test "a token that is not valid yet is refused" do
    assert_invalid signed(google(nbf: 5.minutes.from_now.to_i))
  end

  test "a token missing a required claim is refused" do
    %i[iss aud sub exp iat nonce].each do |claim|
      assert_invalid signed(google.except(claim))
    end
  end

  test "an empty or overlong subject is refused" do
    assert_invalid signed(google(sub: ""))
    assert_invalid signed(google(sub: "s" * 256))
    assert_invalid signed(google(sub: 12345))
  end

  test "an unsigned token with alg none is refused" do
    assert_invalid unsigned(google, { alg: "none", kid: KID })
  end

  test "an HS256 token keyed with the public key's bytes is refused" do
    assert_invalid hmac_signed(google, KEY.public_key.to_pem)
    assert_invalid hmac_signed(google, KEY.public_key.to_der)
  end

  test "a header alg that differs from RS256 only in case is refused" do
    assert_equal "subject-1", verify(rsa_signed(google, { alg: "RS256", kid: KID })).subject
    assert_invalid rsa_signed(google, { alg: "rs256", kid: KID })
  end

  test "a token signed with RS512 is refused" do
    assert_invalid signed(google, algorithm: "RS512")
  end

  test "a token whose key id is not listed is refused" do
    assert_invalid signed(google, kid: "unknown-kid")
    assert_invalid signed(google, kid: nil)
  end

  test "a token signed by a key the provider does not hold is refused" do
    assert_invalid signed(google, key: OTHER_KEY)
  end

  test "a token whose payload was changed after signing is refused" do
    header, _, signature = signed(google).split(".")
    changed = Base64.urlsafe_encode64(google(sub: "someone-else").to_json, padding: false)

    assert_invalid [ header, changed, signature ].join(".")
  end

  test "a token with a critical header is refused" do
    token = JWT.encode(google, KEY, "RS256", { kid: KID, crit: [ "exp" ] })

    assert_invalid token
  end

  test "a nonce other than the one given is refused" do
    assert_invalid signed(google(nonce: "another-nonce"))
    assert_invalid signed(google(nonce: [ NONCE ]))
  end

  test "malformed input is refused" do
    [ "", "not-a-jwt", "a.b.c", "#{"x" * 9_000}.y.z" ].each { assert_invalid it }
  end
end
