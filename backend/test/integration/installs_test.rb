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

  test "an install checks itself with its token and sees its id" do
    post "/installs"
    install_id, token = response.parsed_body.values_at("install_id", "token")

    get "/install", headers: bearer(token)

    assert_response :ok
    assert_equal({ "install_id" => install_id }, response.parsed_body)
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

  test "one address can sign up ten installs an hour and is refused after that" do
    InstallsController::SIGN_UPS_PER_HOUR.times { post "/installs" }
    assert_response :created

    assert_no_difference("Install.count") { post "/installs" }
    assert_response :too_many_requests

    travel 61.minutes do
      post "/installs"
    end
    assert_response :created
  end

  test "IPv6 addresses in one /64 share the sign-up limit" do
    InstallsController::SIGN_UPS_PER_HOUR.times { |n| post "/installs", env: { "REMOTE_ADDR" => "2001:db8:0:1::#{n + 1}" } }
    assert_response :created

    post "/installs", env: { "REMOTE_ADDR" => "2001:db8:0:1:ffff:ffff:ffff:ffff" }

    assert_response :too_many_requests
  end

  test "IPv6 addresses in another /64 and other IPv4 addresses keep their own sign-up limits" do
    InstallsController::SIGN_UPS_PER_HOUR.times { post "/installs", env: { "REMOTE_ADDR" => "2001:db8:0:1::1" } }

    [ "2001:db8:0:2::1", "198.51.100.24" ].each do |address|
      post "/installs", env: { "REMOTE_ADDR" => address }

      assert_response :created, address
    end
  end

  test "an install registers as a phone unless the app says it runs on a Google Play test device" do
    post "/installs"
    post "/installs", params: { device: "test_lab" }, as: :json

    assert_equal %w[phone test_lab], Install.order(:created_at).pluck(:device)
  end

  test "an install guessed to be a test device is a phone once it calls more than a day after it registered" do
    travel_to Time.utc(2026, 12, 22, 18)
    install, token = Install.register(device: :likely_test_lab)

    { 23.hours => "likely_test_lab", 2.hours => "phone" }.each do |later, device|
      travel later
      get "/install", headers: bearer(token)

      assert_equal device, install.reload.device
    end
  end

  test "an unknown device or a guessed one is refused" do
    [ "tablet", "likely_test_lab" ].each do |device|
      assert_no_difference("Install.count") { post "/installs", params: { device: }, as: :json }
      assert_response :bad_request
    end
  end
end
