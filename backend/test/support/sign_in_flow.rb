module SignInFlow
  include IdentityTokens

  def use_fake_providers(**)
    @key_server = FakeVendor.new
    @kept_providers = Rails.configuration.x.sign_in_providers
    Rails.configuration.x.sign_in_providers = fake_providers(@key_server.url, **)
  end

  def restore_providers
    Rails.configuration.x.sign_in_providers = @kept_providers
    @key_server.close
  end

  def serve_keys = @key_server.reply(200, jwks, { "Cache-Control" => "max-age=3600" })

  def nonce_for(token)
    post "/sign_in/nonce", headers: bearer(token)
    response.parsed_body.fetch("nonce")
  end

  def sign_in_with(token, id_token, provider: "google", **fields)
    post "/sign_in", params: { provider:, id_token:, **fields }, headers: bearer(token), as: :json
  end

  def sign_in(token, provider: "google", sub: "subject-1", **)
    sign_in_with(token, signed(claims_for(provider, nonce: nonce_for(token), sub:)), provider:, **)
    response.parsed_body
  end

  def apple_sign_in(token, sub: "apple-subject", refresh_token: "refresh-1")
    apple_grants(sub, refresh_token)
    sign_in(token, provider: "apple", sub:, authorization_code: AppleId::CODE)
  end
end
