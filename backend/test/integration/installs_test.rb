require "test_helper"

class InstallsTest < ActionDispatch::IntegrationTest
  test "registering returns an install id and a token once" do
    post "/installs"

    assert_response :created
    assert_match(/\A\h{8}-\h{4}-\h{4}-\h{4}-\h{12}\z/, response.parsed_body["install_id"])
    assert_operator response.parsed_body["token"].length, :>=, 32
  end

  test "the backend keeps a digest of the token, not the token" do
    post "/installs"
    token = response.parsed_body["token"]

    refute Install.where(token_digest: token).exists?
  end

  test "an install checks itself with its token and sees today's usage" do
    token = register

    get "/install", headers: bearer(token)

    assert_response :ok
    assert_equal 0, response.parsed_body["turns_today"]
    assert_equal Rails.configuration.x.daily_turn_limit, response.parsed_body["daily_turn_limit"]
  end

  test "a missing token is unauthorized" do
    get "/install"

    assert_response :unauthorized
  end

  test "a wrong token is unauthorized" do
    register

    get "/install", headers: bearer("not-a-real-token")

    assert_response :unauthorized
  end

  test "two registrations get different installs and tokens" do
    first = register
    second = register

    refute_equal first, second
    get "/install", headers: bearer(first)
    first_id = response.parsed_body["install_id"]
    get "/install", headers: bearer(second)
    refute_equal first_id, response.parsed_body["install_id"]
  end
end
