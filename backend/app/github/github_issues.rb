class GithubIssues
  API_VERSION = "2022-11-28"
  OPEN_TIMEOUT_S = 3
  READ_TIMEOUT_S = 5
  DELETE_ISSUE = { query: "mutation($id: ID!) { deleteIssue(input: { issueId: $id }) { clientMutationId } }" }.freeze
  GONE = 410
  TURNED_AWAY = [ 401, 403, 429 ].freeze

  Refused = Class.new(StandardError)
  Unavailable = Class.new(Refused)

  def self.configured(config = Rails.configuration.x)
    config.feedback_issues&.then { new(it, url: config.github_api_url) }
  end

  def initialize(target, url:)
    @token = target.token
    @uri = URI("#{url}/repos/#{target.repo}/issues")
    @graphql = URI("#{url}/graphql")
  end

  def open(issue)
    status, body = post(issue.to_h.to_json)
    raise refusal(status), "github answered #{status}" unless status == 201
    number = JSON.parse(body).fetch("number")
    raise Refused, "github answered with no issue number" unless number.is_a?(Integer) && number.positive?
    number
  rescue JSON::ParserError, KeyError, TypeError
    raise Refused, "github answered with no issue number"
  end

  def delete(number)
    node_id = node_id(number) or return
    status, body = post(DELETE_ISSUE.merge(variables: { id: node_id }).to_json, to: @graphql)
    raise refusal(status), "github answered #{status} to the delete" unless status == 200
    raise Refused, "github refused the delete" if JSON.parse(body)["errors"].present?
  rescue JSON::ParserError
    raise Refused, "github answered the delete with no json"
  end

  private

  def node_id(number)
    status, body = VendorHttp.call(URI("#{@uri}/#{number}"), open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S) { it.get("#{@uri.path}/#{number}", headers) }
    return nil if status == GONE
    raise refusal(status), "github answered #{status} for issue #{number}" unless status == 200
    JSON.parse(body).fetch("node_id")
  rescue VendorHttp::Down => e
    raise Unavailable, "github did not answer: #{e.message}"
  rescue KeyError
    raise Refused, "github answered issue #{number} with no node id"
  end

  def post(body, to: @uri)
    VendorHttp.post(to, body, headers, open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S)
  rescue VendorHttp::Down => e
    raise Unavailable, "github did not answer: #{e.message}"
  end

  def refusal(status) = status >= 500 || TURNED_AWAY.include?(status) ? Unavailable : Refused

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
