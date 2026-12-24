require "test_helper"

class ConsultFallbackTest < ServerTestCase
  include ConsultRequests

  NEON_PATH = "/v1beta/models/gemini-4-neon:generateContent".freeze
  NEON_ANSWER = "Gemini says the vacuum hose.".freeze

  def neon_answers(text = NEON_ANSWER, finish: "STOP")
    body = { candidates: [ { content: { role: "model", parts: [ { text: } ] }, finishReason: finish } ] }.to_json
    vendor_replies(body)
  end

  def refused_by_anthropic(status = 401, type: "authentication_error", message: "invalid x-api-key")
    vendor_replies({ type: "error", error: { type:, message: } }.to_json, status:)
  end

  test "Anthropic refusing the key falls back to gemini-4-neon, which answers the consult" do
    token = register
    refused_by_anthropic
    neon_answers

    response = nil
    log = capture_log { response = consult(token) }

    assert_equal "201", response.code
    assert_equal NEON_ANSWER, json(response)["answer"]
    assert_equal [ OPUS_PATH, NEON_PATH ], opus_requests.map(&:target)
    assert_match(/consult_fallback model=gemini-4-neon why=opus_refused/, log)
  end

  test "every Anthropic error status falls back to gemini-4-neon" do
    token = register
    [ 400, 429, 529 ].each_with_index do |status, n|
      refused_by_anthropic(status)
      neon_answers

      assert_equal "201", consult(token, codes: [ "P030#{n + 1}" ]).code, status
    end
  end

  test "an Anthropic account with no credit left falls back to gemini-4-neon" do
    token = register
    refused_by_anthropic(400, type: "invalid_request_error", message: "Your credit balance is too low to access the Anthropic API.")
    neon_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal NEON_ANSWER, json(response)["answer"]
    assert_equal [ OPUS_PATH, NEON_PATH ], opus_requests.map(&:target)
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
    test "#{what} at Anthropic opens an account stop issue, and Gemini still answers the user" do
      token = register
      vendor_replies({ type: "error", error: }.to_json, status:)
      neon_answers

      filing_issues do |github|
        github.reply(201, { number: 4 }.to_json)

        assert_equal NEON_ANSWER, json(consult(token))["answer"]
        assert_equal [ "Otto's Anthropic account is out of credits or at its spend limit", [ "account-stop" ] ], JSON.parse(github.requests.pop(timeout: 5).body).values_at("title", "labels")
      end
    end
  end

  test "Gemini still answers when GitHub refuses the issue" do
    token = register
    refused_by_anthropic(402, type: "billing_error", message: "Check your payment details.")
    neon_answers

    filing_issues do |github|
      github.reply(502, "{}")

      assert_equal NEON_ANSWER, json(consult(token))["answer"]
      assert_equal 1, github.requests.size
    end
  end

  test "a refusal that is not about money opens no issue" do
    filing_issues do |github|
      { 400 => "messages: at least one message is required", 401 => "invalid x-api-key", 429 => "This request would exceed your organization's rate limit", 529 => "Overloaded" }.each do |status, message|
        refused_by_anthropic(status, type: "some_error", message:)
        neon_answers
        assert_equal "201", consult(register).code, status
      end

      assert_equal 0, github.requests.size
    end
  end

  test "a backend without the Anthropic key asks gemini-4-neon without calling Anthropic" do
    token = register
    neon_answers

    response = nil
    log = without_anthropic_key { capture_log { response = consult(token) } }

    assert_equal "201", response.code
    assert_equal [ NEON_PATH ], opus_requests.map(&:target)
    assert_match(/consult_fallback model=gemini-4-neon why=opus_unconfigured/, log)
  end

  test "Opus answering with no whole answer is a failure, not a fallback" do
    token = register
    opus_answers("It is most likely the", stop: "max_tokens")

    assert_equal "502", consult(token).code
    assert_equal [ OPUS_PATH ], opus_requests.map(&:target)
  end

  test "a fallback answer that is cut off counts, since it was paid for" do
    token = register
    refused_by_anthropic
    neon_answers(nil, finish: "MAX_TOKENS")

    assert_equal "502", consult(token).code
    assert_equal 1, Install.authenticate(token).consults.count
  end

  test "a consult that both models refuse is given back, since neither was paid for" do
    token = register
    refused_by_anthropic
    vendor_replies({ error: { code: 503 } }.to_json, status: 503)

    assert_equal "502", consult(token).code
    assert_equal [ 0, 0 ], [ Install.authenticate(token).consults.count, ConsultDay.used_on(Date.current) ]
  end

  test "a slow refusal leaves the fallback only what is left of the time the phone waits" do
    refused_by_anthropic
    @gemini.reply { sleep }
    started = Process.clock_gettime(Process::CLOCK_MONOTONIC)

    assert_raises(Net::ReadTimeout) { ConsultRun.new("The facts.", within_s: GeminiUpstream::OPEN_TIMEOUT_S + 1).answer }
    assert_in_delta 1, Process.clock_gettime(Process::CLOCK_MONOTONIC) - started, 0.9
  end

  test "Rails gives up on a consult before the phone does" do
    phone = Rails.root.join("../shared/voice/src/commonMain/kotlin/app/otto/voice/VendorWait.kt").read[/CONSULT_TIMEOUT_MS = ([\d_]+)L/, 1].delete("_").to_i / 1_000

    assert_operator OpusConsult::OPEN_TIMEOUT_S + OpusConsult::READ_TIMEOUT_S, :<=, ConsultRun::ANSWER_WITHIN_S
    assert_operator ConsultRun::ANSWER_WITHIN_S, :<, phone
    assert_operator Consult::RUNS_FOR, :>, ConsultRun::ANSWER_WITHIN_S
  end
end
