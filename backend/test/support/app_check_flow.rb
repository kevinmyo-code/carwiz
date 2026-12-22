module AppCheckFlow
  extend ActiveSupport::Concern

  SERVICE_KEY = OpenSSL::PKey::RSA.generate(2048)
  SERVICE_EMAIL = "app-check@test-project.iam.gserviceaccount.com".freeze
  SERVICE_KEY_ID = "test-service-key-1".freeze
  TEAM_ID = "ABCDE12345".freeze
  APP_ID = "#{TEAM_ID}.com.kevinmyo.otto".freeze
  APPLE = AppAttestAuthority.new
  SETTINGS = %i[play_integrity_account apple_team_id app_check_enforced_from app_attest_root google_oauth_url play_integrity_url cartesia_url].freeze

  included do
    setup do
      @google, @cartesia = FakeVendor.new, FakeVendor.new
      @kept_settings = SETTINGS.to_h { [ it, settings.public_send(it) ] }
      set_up_app_check
    end

    teardown do
      @kept_settings.each { |name, value| settings.public_send("#{name}=", value) }
      [ @google, @cartesia ].each(&:close)
    end
  end

  def settings = Rails.configuration.x

  def set_up_app_check(android: true, ios: true, enforced_from: nil)
    settings.play_integrity_account = (GoogleServiceAccount.new(client_email: SERVICE_EMAIL, private_key_id: SERVICE_KEY_ID, private_key: SERVICE_KEY) if android)
    settings.apple_team_id = (TEAM_ID if ios)
    settings.app_check_enforced_from = enforced_from
    settings.app_attest_root = APPLE.root
    settings.google_oauth_url = settings.play_integrity_url = @google.url
    settings.cartesia_url = @cartesia.url
  end

  def ask_keys(token)
    @cartesia.reply(200, { token: "cartesia-access-token" }.to_json)
    post "/voice_tokens", headers: bearer(token)
    response.parsed_body
  end

  def offer_to(token) = ask_keys(token).fetch("app_check")

  def nonce_bytes(offer) = Base64.urlsafe_decode64(offer.fetch("nonce"))

  def prove(token, body)
    post "/app_checks", params: body, headers: bearer(token), as: :json
    response.parsed_body
  end

  def check_of(token) = Install.authenticate(token).app_check

  def judged(token) = check_of(token).then { [ it.outcome, it.reasons ] }

  def report(token, why, platform: "android", challenge: offer_to(token)["challenge"])
    prove(token, { platform:, challenge:, unproven: why })
  end

  def google_grants = @google.reply(200, { access_token: "google-access-token", expires_in: 3599 }.to_json)

  def google_decodes(payload) = @google.reply(200, { tokenPayloadExternal: payload }.to_json)

  def genuine_payload(nonce)
    {
      requestDetails: { requestPackageName: "com.kevinmyo.otto", nonce:, timestampMillis: "1797800000000" },
      appIntegrity: { appRecognitionVerdict: "PLAY_RECOGNIZED", packageName: "com.kevinmyo.otto", certificateSha256Digest: [ "abc" ], versionCode: "42" },
      deviceIntegrity: { deviceRecognitionVerdict: %w[MEETS_BASIC_INTEGRITY MEETS_DEVICE_INTEGRITY] },
      accountDetails: { appLicensingVerdict: "LICENSED" }
    }
  end

  def prove_android(token, offer: offer_to(token), changes: {})
    google_grants
    google_decodes(genuine_payload(offer["nonce"]).deep_merge(changes))
    prove(token, { platform: "android", challenge: offer["challenge"], integrity_token: "play-token-sentinel" })
  end

  def prove_iphone(token, offer: offer_to(token), **broken)
    phone = AppAttestPhone.new(APPLE, app_id: APP_ID)
    prove(token, { platform: "ios", challenge: offer["challenge"], key_id: Base64.strict_encode64(phone.key_id), attestation: Base64.strict_encode64(phone.attest(nonce_bytes(offer), **broken)) })
  end
end
