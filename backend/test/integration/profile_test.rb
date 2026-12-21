require "test_helper"

class ProfileTest < ActionDispatch::IntegrationTest
  include SignInFlow

  setup do
    use_fake_providers
    serve_keys
    @token = register
    @user_id = sign_in(@token, sub: "first")["user_id"]
  end

  teardown { restore_providers }

  def rename(name, token: @token, **extra)
    patch "/profile", params: { name:, **extra }, headers: bearer(token), as: :json
  end

  def profile(token = @token)
    get "/profile", headers: bearer(token)
    response.parsed_body
  end

  test "a new user's profile has no name" do
    assert_equal({ "user_id" => @user_id, "name" => nil }, profile)
    assert_response :ok
  end

  test "a name is trimmed, kept, and read back from every install of the user" do
    other = register
    sign_in(other, sub: "first")

    rename("  José 🚗\u00A0")

    assert_response :ok
    assert_equal({ "user_id" => @user_id, "name" => "José 🚗" }, response.parsed_body)
    assert_equal "José 🚗", profile(other)["name"]
  end

  test "a name of 80 characters is kept" do
    rename("n" * 80)

    assert_response :ok
    assert_equal "n" * 80, User.find(@user_id).name
  end

  test "a name that is empty, too long, or holds control characters is refused and the name stays" do
    rename("Kevin")
    [ "", "   ", "n" * 81, "Ke\nvin", "Ke\tvin", "Ke\u0000vin", "Kevin\u202E", "Ke\u2028vin", 42, [ "Kevin" ], { first: "Kevin" } ].each do |bad|
      rename(bad)

      assert_response :bad_request, bad.inspect
      assert response.parsed_body["error"].present?
    end
    assert_equal "Kevin", User.find(@user_id).name
  end

  test "a request without a name is refused" do
    patch "/profile", headers: bearer(@token), as: :json

    assert_response :bad_request
  end

  test "an install that is not signed in has no profile" do
    other = register

    assert_equal({ "error" => "not_signed_in" }, profile(other))
    assert_response :forbidden
    rename("Kevin", token: other)
    assert_response :forbidden
    assert_nil User.find(@user_id).name
  end

  test "another user's install reads and changes only its own profile, whatever user id it sends" do
    rename("First")
    intruder = register
    theirs = sign_in(intruder, sub: "second")["user_id"]

    get "/profile", params: { user_id: @user_id }, headers: bearer(intruder)
    assert_equal({ "user_id" => theirs, "name" => nil }, response.parsed_body)
    rename("Hijacked", token: intruder, user_id: @user_id, id: @user_id)

    assert_equal({ "user_id" => theirs, "name" => "Hijacked" }, response.parsed_body)
    assert_equal "First", User.find(@user_id).name
  end
end
