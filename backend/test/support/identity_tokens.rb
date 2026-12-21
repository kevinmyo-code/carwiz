module IdentityTokens
  KEY = OpenSSL::PKey::RSA.generate(2048)
  OTHER_KEY = OpenSSL::PKey::RSA.generate(2048)
  KID = "test-key-1".freeze
  WEB_CLIENT = "web-client.apps.googleusercontent.com".freeze
  ANDROID_CLIENT = "android-client.apps.googleusercontent.com".freeze
  APPLE_CLIENT = "com.kevinmyo.otto".freeze
  ISSUERS = { "google" => "https://accounts.google.com", "apple" => "https://appleid.apple.com" }.freeze
  AUDIENCES = { "google" => WEB_CLIENT, "apple" => APPLE_CLIENT }.freeze

  def fake_providers(url, google_client_ids: "#{WEB_CLIENT},#{ANDROID_CLIENT}")
    SignInProvider.table("GOOGLE_CLIENT_IDS" => google_client_ids)
      .to_h { |name, provider| [ name, provider.with(jwks_url: "#{url}/#{name}/keys") ] }
  end

  def jwks(*keys)
    pairs = keys.empty? ? [ [ KID, KEY ] ] : keys
    { keys: pairs.map { |kid, key| JWT::JWK.new(key.public_key, { kid:, alg: "RS256", use: "sig" }).export } }.to_json
  end

  def claims_for(provider, nonce:, sub: "subject-1", at: Time.current)
    { iss: ISSUERS.fetch(provider), aud: AUDIENCES.fetch(provider), sub:, iat: at.to_i, exp: (at + 1.hour).to_i, nonce: }
  end

  def signed(claims, key: KEY, kid: KID, algorithm: "RS256")
    JWT.encode(claims, key, algorithm, { kid: }.compact)
  end

  def unsigned(claims, header)
    "#{signing_input(claims, header)}."
  end

  def rsa_signed(claims, header)
    input = signing_input(claims, header)
    "#{input}.#{Base64.urlsafe_encode64(KEY.sign("SHA256", input), padding: false)}"
  end

  def hmac_signed(claims, secret)
    input = signing_input(claims, { alg: "HS256", kid: KID })
    "#{input}.#{Base64.urlsafe_encode64(OpenSSL::HMAC.digest("SHA256", secret, input), padding: false)}"
  end

  def signing_input(claims, header)
    [ header, claims ].map { Base64.urlsafe_encode64(it.to_json, padding: false) }.join(".")
  end
end
