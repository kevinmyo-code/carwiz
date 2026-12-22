module AppleId
  SIGNING_KEY = OpenSSL::PKey::EC.generate("prime256v1")
  KEY_ID = "KEY1234567".freeze
  TEAM_ID = "TEAM123456".freeze
  CODE = "authorization-code-sentinel".freeze
  SETTINGS = %i[apple_id_url apple_sign_in_key].freeze

  def use_fake_apple
    @apple = FakeVendor.new
    @kept_apple = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    Rails.configuration.x.apple_id_url = @apple.url
    Rails.configuration.x.apple_sign_in_key = AppleSignInKey.new(team_id: TEAM_ID, key_id: KEY_ID, private_key: SIGNING_KEY)
  end

  def restore_apple
    @kept_apple.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    @apple.close
  end

  def without_apple_key = Rails.configuration.x.apple_sign_in_key = nil

  def apple_grants(sub, refresh_token)
    id_token = JWT.encode({ sub: }, IdentityTokens::KEY, "RS256")
    @apple.reply(200, { access_token: "apple-access-token", token_type: "Bearer", expires_in: 3600, refresh_token:, id_token: }.to_json)
  end

  def apple_refuses(error) = @apple.reply(400, { error: }.to_json)

  def apple_fails = @apple.reply(503, "<html>down</html>")

  def apple_revokes = @apple.reply(200, "")

  def asked_of_apple
    Array.new(@apple.requests.size) { @apple.requests.pop }.map do |request|
      { path: request.target, type: request.headers["content-type"], form: URI.decode_www_form(request.body).to_h }
    end
  end

  def claims_of_secret(secret)
    JWT.decode(secret, SIGNING_KEY, true, algorithm: "ES256")
  end
end
