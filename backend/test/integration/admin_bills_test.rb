require "test_helper"

class AdminBillsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze
  SETTINGS = %i[feedback_read_key cartesia_url cartesia_admin_api_key cost_explorer_url aws_cost_access_key_id aws_cost_secret_access_key].freeze

  setup do
    @kept = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    @cartesia = FakeVendor.new
    @aws = FakeVendor.new
    Rails.configuration.x.feedback_read_key = KEY
    Rails.configuration.x.cartesia_url = @cartesia.url
    Rails.configuration.x.cost_explorer_url = @aws.url
  end

  teardown do
    @kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    @cartesia.close
    @aws.close
  end

  def set_up_vendors
    Rails.configuration.x.cartesia_admin_api_key = "sk_car_admin_test"
    Rails.configuration.x.aws_cost_access_key_id = "AKIDCOSTEXAMPLE"
    Rails.configuration.x.aws_cost_secret_access_key = "test-cost-secret"
  end

  def bills(key: KEY)
    get "/admin/bills", headers: { "X-Otto-Admin-Key" => key }.compact
    response.parsed_body
  end

  test "cartesia credits and aws costs for the month so far, with gemini as a link" do
    set_up_vendors
    @cartesia.reply(200, { data: [ { start_ts: "2026-12-01T00:00:00Z", credits: 30_000 }, { start_ts: "2026-12-02T00:00:00Z", credits: 12_800 } ] }.to_json)
    @aws.reply(200, { ResultsByTime: [ { Groups: [
      { Keys: [ "Amazon Bedrock" ], Metrics: { UnblendedCost: { Amount: "1.234", Unit: "USD" } } },
      { Keys: [ "Amazon Lightsail" ], Metrics: { UnblendedCost: { Amount: "3.40", Unit: "USD" } } },
      { Keys: [ "Tax" ], Metrics: { UnblendedCost: { Amount: "0", Unit: "USD" } } }
    ] } ] }.to_json)

    body = travel_to(Time.utc(2026, 12, 19, 15)) { bills }

    assert_response :ok
    assert_equal [ "ok", 42_800, 214 ], body["cartesia"].values_at("status", "credits", "cents")
    assert_equal [ "ok", 463 ], body["aws"].values_at("status", "cents")
    assert_equal [ { "name" => "Amazon Lightsail", "cents" => 340 }, { "name" => "Amazon Bedrock", "cents" => 123 } ], body["aws"]["services"]
    assert_equal "no_api", body.dig("gemini", "status")
    asked = @cartesia.requests.pop
    assert_equal "/usage/credits?start_ts=2026-12-01T00%3A00%3A00Z&end_ts=2026-12-20T00%3A00%3A00Z&interval=day", asked.target
    assert_equal "Bearer sk_car_admin_test", asked.headers["authorization"]
    costs = @aws.requests.pop
    assert_equal "AWSInsightsIndexService.GetCostAndUsage", costs.headers["x-amz-target"]
    assert_match(%r{\AAWS4-HMAC-SHA256 Credential=AKIDCOSTEXAMPLE/20261219/us-east-1/ce/aws4_request}, costs.headers["authorization"])
    asked_aws = JSON.parse(costs.body)
    assert_equal({ "Start" => "2026-12-01", "End" => "2026-12-20" }, asked_aws["TimePeriod"])
    assert_equal({ "Not" => { "Dimensions" => { "Key" => "RECORD_TYPE", "Values" => %w[Credit Refund] } } }, asked_aws["Filter"])
    assert_not_includes response.body, "test-cost-secret"
  end

  test "a vendor without its key reads as not set up and is not asked" do
    body = bills

    assert_equal [ "not_set_up", "not_set_up" ], [ body.dig("cartesia", "status"), body.dig("aws", "status") ]
    assert_empty @cartesia.requests
  end

  test "anthropic reads as not set up, with a link to its bill" do
    set_up_vendors

    assert_equal({ "status" => "not_set_up", "spend_url" => "https://platform.claude.com/spending/cost" }, bills["anthropic"])
  end

  test "a vendor that refuses reads as unavailable with the reason, never as zero" do
    set_up_vendors
    @cartesia.reply(401, { error: "bad key" }.to_json)
    @aws.reply(200, "not json")

    body = bills

    assert_equal({ "status" => "unavailable", "error" => "cartesia answered 401" }, body["cartesia"])
    assert_equal({ "status" => "unavailable", "error" => "cost explorer answered with JSON that is not readable" }, body["aws"])
  end

  test "no key or a wrong key is not found" do
    [ nil, "wrong" ].each do |key|
      bills(key:)
      assert_response :not_found
    end
  end
end
