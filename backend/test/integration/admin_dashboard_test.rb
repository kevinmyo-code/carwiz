require "test_helper"

class AdminDashboardTest < ActionDispatch::IntegrationTest
  test "the page may run only its own script, and talk only to this server" do
    get "/admin"

    assert_response :ok
    policy = response.headers["Content-Security-Policy"].split("; ").to_h { it.split(" ", 2) }
    own = response.body[%r{<script>(.*?)</script>}m, 1]
    assert_equal "'none'", policy["default-src"]
    assert_equal "'sha256-#{Digest::SHA256.base64digest(own)}'", policy["script-src"]
    assert_equal "'self'", policy["connect-src"]
    assert_equal "'none'", policy["frame-ancestors"]
  end
end
