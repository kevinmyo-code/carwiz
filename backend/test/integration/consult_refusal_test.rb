require "test_helper"

class ConsultRefusalTest < ServerTestCase
  include ConsultRequests

  def refused_by_anthropic(status = 401, type: "authentication_error", message: "invalid x-api-key")
    vendor_replies({ type: "error", error: { type:, message: } }.to_json, status:)
  end

  def assert_given_back(token, response, message = nil)
    assert_equal "502", response.code, message
    assert_equal({ "error" => "the consult model gave no answer" }, json(response), message)
    assert_equal [ 0, 0 ], [ Install.authenticate(token).consults.count, ConsultDay.used_on(Date.current) ], message
  end

  test "a consult that Anthropic refuses is a failure that is given back, since nobody paid for it" do
    token = register
    [ 400, 401, 429, 529 ].each do |status|
      refused_by_anthropic(status)

      assert_given_back(token, consult(token), status)
    end
    assert_equal [ OPUS_PATH ] * 4, opus_requests.map(&:target)
  end

  test "the same codes can be asked again right after a refusal" do
    token = register
    refused_by_anthropic(529, type: "overloaded_error", message: "Overloaded")
    opus_answers

    assert_equal %w[502 201], 2.times.map { consult(token).code }
  end

  test "a backend without the Anthropic key fails the consult, says why in the log, and calls nobody" do
    token = register

    response = nil
    log = without_anthropic_key { capture_log { response = consult(token) } }

    assert_given_back(token, response)
    assert_empty opus_requests
    assert_match(/consult why=offer_after_codes outcome=failed status=502 failed=OpusConsult::Unconfigured/, log)
  end

  def filing_issues
    github = FakeVendor.new
    kept = %i[github_api_url feedback_issues].index_with { Rails.configuration.x.public_send(it) }
    Rails.configuration.x.github_api_url = github.url
    Rails.configuration.x.feedback_issues = FeedbackIssuesTarget::Target.new(token: "test-issues-token", repo: "owner/reports")
    yield github
  ensure
    kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    github.close
  end

  OUT_OF_CREDIT = {
    "a payment problem" => [ 402, { type: "billing_error", message: "Check your payment details." } ],
    "an empty balance" => [ 400, { type: "invalid_request_error", message: "Your credit balance is too low to access the Anthropic API." } ],
    "the organization's limit" => [ 400, { type: "invalid_request_error", message: "You have reached your specified API usage limits. You will regain access on 2027-01-01 at 00:00 UTC." } ],
    "the workspace's limit" => [ 400, { type: "invalid_request_error", message: "You have reached your specified workspace API usage limits." } ],
    "the monthly spend cap" => [ 429, { type: "rate_limit_error", message: "You have reached your API usage limits.", details: { error_code: "enforced_spend_limit_reached" } } ]
  }.freeze

  OUT_OF_CREDIT.each do |what, (status, error)|
    test "#{what} at Anthropic opens an account stop issue" do
      vendor_replies({ type: "error", error: }.to_json, status:)

      filing_issues do |github|
        github.reply(201, { number: 4 }.to_json)

        assert_equal "502", consult(register).code
        assert_equal [ "Otto's Anthropic account is out of credits or at its spend limit", [ "account-stop" ] ], JSON.parse(github.requests.pop(timeout: 5).body).values_at("title", "labels")
      end
    end
  end

  test "GitHub refusing the issue changes nothing for the user" do
    token = register
    refused_by_anthropic(402, type: "billing_error", message: "Check your payment details.")

    filing_issues do |github|
      github.reply(502, "{}")

      assert_given_back(token, consult(token))
      assert_equal 1, github.requests.size
    end
  end

  test "a refusal that is not about money opens no issue" do
    filing_issues do |github|
      { 400 => "messages: at least one message is required", 401 => "invalid x-api-key", 429 => "This request would exceed your organization's rate limit", 529 => "Overloaded" }.each do |status, message|
        refused_by_anthropic(status, type: "some_error", message:)
        assert_equal "502", consult(register).code, status
      end

      assert_equal 0, github.requests.size
    end
  end

  test "Rails gives up on a consult with no talk before an older phone does" do
    older_phone = 40

    assert_operator OpusConsult::OPEN_TIMEOUT_S + OpusConsult::READ_TIMEOUT_S, :<=, ConsultRun::ANSWER_WITHIN_S
    assert_operator ConsultRun::ANSWER_WITHIN_S, :<, older_phone
    assert_operator Consult::RUNS_FOR, :>, ConsultRun::ANSWER_WITHIN_S
  end
end
