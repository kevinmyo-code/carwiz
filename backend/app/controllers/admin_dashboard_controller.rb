class AdminDashboardController < ActionController::API
  PAGE = Rails.root.join("app/dashboard/admin.html").read.freeze

  def self.inline(tag) = PAGE.scan(%r{<#{tag}>(.*?)</#{tag}>}m).flatten.map { "'sha256-#{Digest::SHA256.base64digest(it)}'" }.join(" ")

  CONTENT_SECURITY_POLICY = [
    "default-src 'none'", "script-src #{inline("script")}", "style-src #{inline("style")}", "connect-src 'self'",
    "base-uri 'none'", "form-action 'none'", "frame-ancestors 'none'"
  ].join("; ").freeze

  def show
    response.set_header("Content-Security-Policy", CONTENT_SECURITY_POLICY)
    render html: PAGE.html_safe
  end
end
