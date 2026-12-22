SignInProvider = Data.define(:name, :issuers, :jwks_url, :audiences) do
  def self.table(env)
    {
      "google" => new(
        name: "google",
        issuers: %w[https://accounts.google.com accounts.google.com],
        jwks_url: "https://www.googleapis.com/oauth2/v3/certs",
        audiences: client_ids(env["GOOGLE_CLIENT_IDS"])
      ),
      "apple" => new(
        name: "apple",
        issuers: %w[https://appleid.apple.com],
        jwks_url: "https://appleid.apple.com/auth/keys",
        audiences: client_ids(env["APPLE_CLIENT_IDS"]).presence || [ "com.kevinmyo.otto" ]
      )
    }.freeze
  end

  def self.client_ids(value) = value.to_s.split(",").map(&:strip).reject(&:empty?)

  def configured? = audiences.any?

  def apple? = name == "apple"
end
