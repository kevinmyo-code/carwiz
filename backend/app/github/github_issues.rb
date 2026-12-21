class GithubIssues
  API_VERSION = "2022-11-28"
  OPEN_TIMEOUT_S = 3
  READ_TIMEOUT_S = 5

  Refused = Class.new(StandardError)

  def self.configured(config = Rails.configuration.x)
    config.feedback_issues&.then { new(it, url: config.github_api_url) }
  end

  def initialize(target, url:)
    @token = target.token
    @uri = URI("#{url}/repos/#{target.repo}/issues")
  end

  def open(issue)
    status, body = post(issue.to_h.to_json)
    raise Refused, "github answered #{status}" unless status == 201
    number = JSON.parse(body).fetch("number")
    raise Refused, "github answered with no issue number" unless number.is_a?(Integer) && number.positive?
    number
  rescue JSON::ParserError, KeyError, TypeError
    raise Refused, "github answered with no issue number"
  end

  private

  def post(body)
    VendorHttp.post(@uri, body, headers, open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S)
  rescue VendorHttp::Down => e
    raise Refused, "github did not answer: #{e.message}"
  end

  def headers
    {
      "Authorization" => "Bearer #{@token}",
      "Accept" => "application/vnd.github+json",
      "X-GitHub-Api-Version" => API_VERSION,
      "User-Agent" => "otto-backend",
      "Content-Type" => "application/json"
    }
  end
end
