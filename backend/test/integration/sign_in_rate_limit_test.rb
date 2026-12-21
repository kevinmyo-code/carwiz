require "test_helper"

class SignInRateLimitTest < ActionDispatch::IntegrationTest
  include SignInFlow

  setup do
    use_fake_providers
    @token = register
  end

  teardown { restore_providers }

  def ask_nonce(token, address: "198.51.100.7")
    post "/sign_in/nonce", headers: bearer(token).merge("REMOTE_ADDR" => address)
    response.status
  end

  test "an install gets 20 nonces an hour" do
    statuses = 21.times.map { ask_nonce(@token) }

    assert_equal [ 201 ] * 20 + [ 429 ], statuses
    assert_equal({ "error" => "too_many_sign_in_requests" }, response.parsed_body)
    travel(1.hour + 1.second) { assert_equal 201, ask_nonce(@token) }
  end

  test "an install gets 20 sign-in attempts an hour" do
    statuses = 21.times.map do
      sign_in_with(@token, "not-a-token")
      response.status
    end

    assert_equal [ 401 ] * 20 + [ 429 ], statuses
  end

  test "one address gets 60 nonces an hour across installs" do
    installs = 4.times.map { register }
    statuses = installs.first(3).flat_map { |token| 20.times.map { ask_nonce(token) } }

    assert_equal [ 201 ] * 60, statuses
    assert_equal 429, ask_nonce(installs.last)
    assert_equal 201, ask_nonce(installs.last, address: "203.0.113.9")
  end
end
