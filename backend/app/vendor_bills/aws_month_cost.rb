class AwsMonthCost
  REGION = "us-east-1"
  SERVICE = "ce"
  TARGET = "AWSInsightsIndexService.GetCostAndUsage"
  BEFORE_CREDITS = { Not: { Dimensions: { Key: "RECORD_TYPE", Values: %w[Credit Refund] } } }.freeze
  SECRETS = %i[aws_cost_access_key_id aws_cost_secret_access_key].freeze

  Unreadable = Class.new(StandardError)

  def self.configured(config = Rails.configuration.x)
    return nil if SECRETS.any? { config.public_send(it).blank? }
    new(url: config.cost_explorer_url, access_key_id: config.aws_cost_access_key_id, secret_access_key: config.aws_cost_secret_access_key)
  end

  def initialize(url:, access_key_id:, secret_access_key:)
    @uri = URI("#{url}/")
    @signer = Aws::Sigv4::Signer.new(service: SERVICE, region: REGION, access_key_id:, secret_access_key:)
  end

  def month(today)
    services = groups(today).map { { name: it.fetch("Keys").first, cents: (Float(it.dig("Metrics", "UnblendedCost", "Amount")) * 100).round } }
    { cents: services.sum { it[:cents] }, services: services.select { it[:cents].positive? }.sort_by { -it[:cents] } }
  rescue KeyError, TypeError, ArgumentError, NoMethodError
    raise Unreadable, "cost explorer answered with costs that are not readable"
  end

  private

  def groups(today)
    body = { TimePeriod: { Start: today.beginning_of_month.iso8601, End: (today + 1).iso8601 }, Granularity: "MONTHLY", Filter: BEFORE_CREDITS, Metrics: [ "UnblendedCost" ], GroupBy: [ { Type: "DIMENSION", Key: "SERVICE" } ] }.to_json
    headers = { "content-type" => "application/x-amz-json-1.1", "x-amz-target" => TARGET }
    signed = @signer.sign_request(http_method: "POST", url: @uri.to_s, headers:, body:)
    status, answer = VendorHttp.post(@uri, body, headers.merge(signed.headers))
    raise Unreadable, "cost explorer answered #{status}" unless status == 200
    JSON.parse(answer).fetch("ResultsByTime").sum([]) { it.fetch("Groups") }
  rescue JSON::ParserError
    raise Unreadable, "cost explorer answered with JSON that is not readable"
  rescue VendorHttp::Down => e
    raise Unreadable, "cost explorer did not answer: #{e.message}"
  end
end
