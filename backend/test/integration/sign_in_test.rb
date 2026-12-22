require "test_helper"

class SignInTest < ActionDispatch::IntegrationTest
  include SignInFlow
  include AppleId
  include DeletionRace

  setup do
    use_fake_providers
    use_fake_apple
    serve_keys
    @token = register
    @install = Install.authenticate(@token)
  end

  teardown do
    restore_providers
    restore_apple
  end

  def google_token(nonce, **claims) = signed(claims_for("google", nonce:).merge(claims))

  test "a nonce lasts ten minutes and only its digest is kept" do
    post "/sign_in/nonce", headers: bearer(@token)

    assert_response :created
    nonce = response.parsed_body.fetch("nonce")
    assert_equal 600, response.parsed_body.fetch("expires_in")
    assert_operator Base64.urlsafe_decode64(nonce).bytesize, :>=, 32
    assert_equal OpenSSL::Digest::SHA256.hexdigest(nonce), @install.reload.sign_in_nonce_digest
    assert_not_includes Install.where(id: @install.id).pluck(Arel.sql("installs::text")).join, nonce
  end

  test "a google sign-in makes a new user and links the install to it" do
    body = sign_in(@token)

    assert_response :ok
    user = User.sole
    assert_equal({ "user_id" => user.id, "name" => nil, "new_user" => true }, body)
    assert_equal [ "google", "subject-1" ], [ user.provider, user.subject ]
    assert_equal user.id, @install.reload.user_id
  end

  test "an apple sign-in makes a new user and links the install to it" do
    body = apple_sign_in(@token, sub: "001234.abcdef")

    assert_response :ok
    assert body["new_user"]
    assert_equal [ "apple", "001234.abcdef" ], User.find(body["user_id"]).values_at(:provider, :subject)
  end

  test "signing in again finds the same user" do
    first = sign_in(@token)
    again = sign_in(@token)

    assert_response :ok
    assert_equal [ first["user_id"], false ], again.values_at("user_id", "new_user")
    assert_equal 1, User.count
  end

  test "a second install with the same account joins the same user" do
    other = register
    first = sign_in(@token)
    second = sign_in(other)

    assert_equal [ first["user_id"], false ], second.values_at("user_id", "new_user")
    assert_equal [ first["user_id"] ] * 2, Install.where(token_digest: [ @token, other ].map { Install.digest(it) }).pluck(:user_id)
  end

  test "the same subject at another provider is another user" do
    serve_keys
    google = sign_in(@token, sub: "same")
    apple = apple_sign_in(@token, sub: "same")

    assert_not_equal google["user_id"], apple["user_id"]
    assert_equal apple["user_id"], @install.reload.user_id
  end

  test "signing in to another account moves the install to it" do
    sign_in(@token, sub: "first")
    second = sign_in(@token, sub: "second")

    assert_equal second["user_id"], @install.reload.user_id
    assert_equal 2, User.count
  end

  test "a nonce works once" do
    token = google_token(nonce_for(@token))
    sign_in_with(@token, token)
    assert_response :ok

    sign_in_with(@token, token)

    assert_response :unauthorized
    assert_equal({ "error" => "no_nonce" }, response.parsed_body)
  end

  test "a refused token uses up the nonce" do
    nonce = nonce_for(@token)
    sign_in_with(@token, google_token(nonce, aud: "someone-else"))
    assert_response :unauthorized
    assert_equal({ "error" => "invalid_token" }, response.parsed_body)

    sign_in_with(@token, google_token(nonce))

    assert_response :unauthorized
    assert_equal({ "error" => "no_nonce" }, response.parsed_body)
    assert_nil @install.reload.user_id
  end

  test "a nonce older than ten minutes is refused" do
    nonce = nonce_for(@token)

    travel(10.minutes + 1.second) { sign_in_with(@token, google_token(nonce)) }

    assert_response :unauthorized
    assert_equal({ "error" => "no_nonce" }, response.parsed_body)
  end

  test "a sign-in without a nonce is refused" do
    sign_in_with(@token, google_token("never-issued"))

    assert_response :unauthorized
    assert_equal({ "error" => "no_nonce" }, response.parsed_body)
  end

  test "a nonce given to another install is refused" do
    theirs = nonce_for(register)
    nonce_for(@token)

    sign_in_with(@token, google_token(theirs))

    assert_response :unauthorized
    assert_equal({ "error" => "invalid_token" }, response.parsed_body)
    assert_equal 0, User.count
  end

  test "a new nonce replaces the one before" do
    old = nonce_for(@token)
    nonce_for(@token)

    sign_in_with(@token, google_token(old))

    assert_response :unauthorized
    assert_equal({ "error" => "invalid_token" }, response.parsed_body)
  end

  test "a token that fails any check links nothing" do
    { iss: "https://evil.example", aud: "other-client", exp: 2.minutes.ago.to_i, iat: 5.minutes.from_now.to_i }.each do |claim, value|
      sign_in_with(@token, google_token(nonce_for(@token), claim => value))

      assert_response :unauthorized, claim
      assert_equal({ "error" => "invalid_token" }, response.parsed_body)
    end
    sign_in_with(@token, unsigned(claims_for("google", nonce: nonce_for(@token)), { alg: "none", kid: KID }))
    assert_response :unauthorized
    assert_equal [ 0, nil ], [ User.count, @install.reload.user_id ]
  end

  test "an unknown provider is a bad request" do
    nonce = nonce_for(@token)

    sign_in_with(@token, google_token(nonce), provider: "facebook")

    assert_response :bad_request
    assert_equal({ "error" => "unknown_provider" }, response.parsed_body)
  end

  test "keys that cannot be fetched make the provider unavailable" do
    JwksCache::CACHES.clear
    restore_providers
    use_fake_providers
    @key_server.reply(503, "{}")

    sign_in_with(@token, google_token(nonce_for(@token)))

    assert_response :service_unavailable
    assert_equal({ "error" => "provider_unavailable" }, response.parsed_body)
  end

  test "google without client ids is not configured and fetches no keys" do
    restore_providers
    use_fake_providers(google_client_ids: "")

    sign_in_with(@token, google_token(nonce_for(@token)))

    assert_response :service_unavailable
    assert_equal({ "error" => "provider_not_configured" }, response.parsed_body)
    assert_equal 0, @key_server.requests.size
  end

  test "sign-in needs the install's token" do
    post "/sign_in/nonce"
    assert_response :unauthorized

    post "/sign_in", params: { provider: "google", id_token: "x" }, as: :json
    assert_response :unauthorized
  end

  test "a sign-in whose install is deleted after its token is checked is unauthorized and makes no user" do
    token = google_token(nonce_for(@token))

    deleted_after_authentication { sign_in_with(@token, token) }

    assert_response :unauthorized
    assert_equal 0, User.count
  end

  test "a sign-in whose user is deleted before the install is linked makes a new user" do
    old = sign_in(@token)["user_id"]
    second = register

    body = user_deleted_before_the_link { sign_in(second) }

    assert_response :ok
    assert_not_equal old, body["user_id"]
    assert_equal [ User.sole.id ] * 2, [ body["user_id"], Install.authenticate(second).user_id ]
  end

  test "signing out unlinks the install and keeps the user" do
    sign_in(@token)

    delete "/sign_in", headers: bearer(@token)

    assert_response :no_content
    assert_nil @install.reload.user_id
    assert_equal 1, User.count
    get "/profile", headers: bearer(@token)
    assert_response :forbidden
  end

  test "signing out twice, or while signed out, is fine" do
    2.times do
      delete "/sign_in", headers: bearer(@token)
      assert_response :no_content
    end
  end
end
