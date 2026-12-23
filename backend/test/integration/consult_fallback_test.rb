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
