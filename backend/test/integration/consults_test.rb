require "test_helper"

class ConsultsTest < RelayTestCase
  NEON_PATH = "/v1beta/models/gemini-4-neon:generateContent".freeze
  ANSWER = "It is most likely the cylinder 1 injector. Check the injector connector first.".freeze

  def consult(token, codes: %w[P0301 P0171], car: "Civic", **fields)
    body = { why: "offer_after_codes", question: "Why does it shake at idle?", car:, codes:, facts: "Car: #{car}.\nFreeze frame: idle, cold engine.", **fields }
    relay(Net::HTTP::Post, "/consults", { "Authorization" => token && "Bearer #{token}", "Content-Type" => "application/json" }.compact, body.to_json)
  end

  def neon_answers(text = ANSWER, finish: "STOP", status: 200, usage: nil)
    parts = [ { text: "Weighing the trims against the misfire.", thought: true }, *([ { text: } ] if text) ]
    body = { candidates: [ { content: { role: "model", parts: }, finishReason: finish } ], usageMetadata: usage }.compact.to_json
    @gemini.reply do |out|
      out.head(status, "application/json")
      out.chunk(body)
      out.finish
    end
  end

  def neon_requests
    requests = []
    requests << @gemini.requests.pop until @gemini.requests.empty?
    requests
  end

  def json(response) = JSON.parse(response.body)

  test "a consult sends the car's facts to gemini-4-neon at low thinking with the key, and answers" do
    token = register
    neon_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal({ "answer" => ANSWER, "reused" => false, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    request = neon_requests.sole
    assert_equal NEON_PATH, request.target
    assert_equal "test-gemini-key", request.headers["x-goog-api-key"]
    sent = JSON.parse(request.body)
    assert_equal "low", sent.dig("generationConfig", "thinkingConfig", "thinkingLevel")
    assert_operator sent.dig("generationConfig", "maxOutputTokens"), :>=, 8_192
    text = sent.dig("contents", 0, "parts", 0, "text")
    assert_includes text, "Freeze frame: idle, cold engine."
    assert_includes text, "Why does it shake at idle?"
    assert_not_includes response.body, "test-gemini-key"
  end

  test "the same codes on the same car reuse the saved answer without calling Gemini or using a consult" do
    token = register
    neon_answers
    consult(token, codes: %w[P0301 P0171])

    response = consult(token, codes: %w[P0171 P0301], why: "user_asked", question: "Are you sure?")

    assert_equal "200", response.code
    assert_equal({ "answer" => ANSWER, "reused" => true, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    assert_equal 1, neon_requests.size
  end

  test "a saved answer is reused for 7 days and not after" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    neon_answers
    consult(token)
    travel 7.days - 1.minute
    assert_equal true, json(consult(token))["reused"]

    travel 2.minutes
    neon_answers("A fresh look says the vacuum hose.")
    response = consult(token)

    assert_equal "201", response.code
    assert_equal "A fresh look says the vacuum hose.", json(response)["answer"]
  end

  test "another car or other codes get a consult of their own" do
    token = register
    3.times { neon_answers }

    consult(token)
    other_car = consult(token, car: "GTI")
    other_codes = consult(token, codes: %w[P0420])

    assert_equal [ "201", "201" ], [ other_car.code, other_codes.code ]
    assert_equal 3, neon_requests.size
  end

  def consult_running(token, codes: %w[P0301 P0171], car: "Civic")
    ask = ConsultAsk.new(why: "user_asked", question: "", car:, codes:, facts: "Car: #{car}.")
    Install.authenticate(token).consults.create!(findings_hmac: ask.findings_hmac(Rails.configuration.x.vin_hash_key), why: "user_asked", day: Date.current)
  end

  test "a consult already running on the same car and codes answers in progress, with no second slot or Gemini call" do
    token = register
    consult_running(token)

    response = consult(token, codes: %w[P0171 P0301])

    assert_equal "409", response.code
    assert_equal({ "in_progress" => true, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    assert_empty neon_requests
    assert_equal 1, Install.authenticate(token).consults.count
  end

  test "a consult running on other codes does not hold up a new one" do
    token = register
    consult_running(token, codes: %w[P0420])
    neon_answers

    assert_equal "201", consult(token).code
  end

  test "a consult left unanswered for longer than one can run is no longer in progress" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    consult_running(token)
    travel Consult::RUNS_FOR + 1.second
    neon_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal 1, json(response)["consults_today"]
  end

  test "a consult that crashed before its answer does not cost a daily slot" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    consult_running(token, codes: %w[P0420])
    travel Consult::RUNS_FOR + 1.second
    2.times { |n| neon_answers; consult(token, codes: [ "P030#{n + 1}" ]) }
    neon_answers

    response = consult(token, codes: %w[P0171])

    assert_equal "201", response.code
    assert_equal 3, json(response)["consults_today"]
  end

  test "a consult still running counts toward the daily cap" do
    token = register
    2.times { |n| neon_answers; consult(token, codes: [ "P030#{n + 1}" ]) }
    consult_running(token, codes: %w[P0420])

    response = consult(token, codes: %w[P0171])

    assert_equal "429", response.code
    assert_equal 3, json(response)["consults_today"]
  end

  test "an in progress answer is logged" do
    token = register
    consult_running(token)

    log = capture_log { consult(token) }

    assert_match(/consult why=offer_after_codes outcome=in_progress status=409/, log)
  end

  test "a consult with no codes is never reused, since its question is the finding" do
    token = register
    2.times { neon_answers }

    consult(token, codes: [], why: "offer_after_pushback")
    response = consult(token, codes: [], why: "offer_after_pushback")

    assert_equal "201", response.code
    assert_equal 2, neon_requests.size
  end

  test "the fourth consult in a day is refused and never reaches Gemini" do
    token = register
    3.times { neon_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }

    response = consult(token, codes: %w[P0300])

    assert_equal "429", response.code
    assert_equal({ "consults_today" => 3, "daily_consult_limit" => 3 }, json(response))
    assert_equal 3, neon_requests.size
  end

  test "a saved answer still answers at the daily cap" do
    token = register
    3.times { neon_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }

    response = consult(token, codes: %w[P0420])

    assert_equal "200", response.code
    assert_equal true, json(response)["reused"]
  end

  test "the daily cap starts again on a new UTC day" do
    token = register
    travel_to Time.utc(2026, 12, 1, 23)
    3.times { neon_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }
    travel 2.hours
    neon_answers

    assert_equal "201", consult(token, codes: %w[P0300]).code
  end

  test "thinking that uses every output token with no answer is a failure that does not use up a consult" do
    token = register
    neon_answers(nil, finish: "MAX_TOKENS")

    response = consult(token)

    assert_equal "502", response.code
    assert_equal({ "error" => "the consult model gave no answer" }, json(response))
    assert_equal 0, Install.authenticate(token).consults.count
  end

  test "an answer cut off at the output cap is a failure, not a short diagnosis" do
    token = register
    neon_answers("It is most likely the", finish: "MAX_TOKENS")

    assert_equal "502", consult(token).code
  end

  test "an answer that is not JSON is a failure" do
    token = register
    @gemini.reply do |out|
      out.head(200, "application/json")
      out.chunk("<html>busy</html>")
      out.finish
    end

    assert_equal "502", consult(token).code
    assert_equal 0, Install.authenticate(token).consults.count
  end

  test "a garbled reply from Gemini gives the consult back" do
    token = register
    @gemini.reply do |out|
      out.head("garbled", "application/json")
      out.finish
    end

    assert_match(/\A5\d\d\z/, consult(token).code)
    assert_equal 0, Install.authenticate(token).consults.count
  end

  test "JSON that is not an object is a failure that gives the consult back" do
    token = register
    @gemini.reply do |out|
      out.head(200, "application/json")
      out.chunk("[1, 2]")
      out.finish
    end

    assert_equal "502", consult(token).code
    assert_equal 0, Install.authenticate(token).consults.count
  end

  test "a blank answer is a failure" do
    token = register
    neon_answers("  \n")

    assert_equal "502", consult(token).code
  end

  test "a Gemini error is a failure that does not use up a consult" do
    token = register
    neon_answers(nil, status: 503)

    assert_equal "502", consult(token).code
    assert_equal 0, Install.authenticate(token).consults.count
  end

  test "a failed consult is not saved for reuse" do
    token = register
    neon_answers(nil, finish: "MAX_TOKENS")
    consult(token)
    neon_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal ANSWER, json(response)["answer"]
  end

  test "a body that holds a VIN is refused before Gemini" do
    token = register

    response = consult(token, facts: "Car: Civic, VIN 1HGCM82633A004352.")

    assert_equal "400", response.code
    assert_empty neon_requests
  end

  test "car talk that holds no VIN reaches Gemini" do
    token = register
    neon_answers

    response = consult(token, question: CarTalk::WITHOUT_A_VIN.join("\n"))

    assert_equal "201", response.code
    assert_equal 1, neon_requests.size
  end

  test "a consult that is not one of the gate's reasons is refused" do
    token = register

    assert_equal "400", consult(token, why: "seemed_hard").code
    assert_equal "400", consult(token, car: "").code
    assert_equal "400", consult(token, codes: [ "not a code" ]).code
    assert_empty neon_requests
  end

  test "a consult without a token is refused" do
    assert_equal "401", consult(nil).code
  end

  test "each consult logs why it ran and how it ended, with no key, car, facts, or answer" do
    token = register
    neon_answers

    log = capture_log { consult(token) }

    assert_match(/consult why=offer_after_codes outcome=reserved status=201/, log)
    [ "test-gemini-key", "Civic", "Freeze frame", "shake at idle", ANSWER ].each { assert_not_includes log, it }
  end

  test "each consult logs the tokens gemini-4-neon used" do
    token = register
    neon_answers(usage: { promptTokenCount: 812, cachedContentTokenCount: 512, candidatesTokenCount: 64, thoughtsTokenCount: 230 })

    log = capture_log { consult(token) }

    assert_match(/gemini_relay leg=consult .*status=200 .*prompt_tokens=812 cached_tokens=512 output_tokens=64 thought_tokens=230/, log)
  end

  test "a count gemini-4-neon left out of its usage logs as zero" do
    token = register
    neon_answers(usage: { promptTokenCount: 812, candidatesTokenCount: 64 })

    log = capture_log { consult(token) }

    assert_match(/gemini_relay leg=consult .*prompt_tokens=812 cached_tokens=0 output_tokens=64 thought_tokens=0/, log)
  end

  test "a consult answer with no usage logs its tokens as none" do
    token = register
    neon_answers

    log = capture_log { consult(token) }

    assert_match(/gemini_relay leg=consult .*prompt_tokens=none cached_tokens=none output_tokens=none thought_tokens=none/, log)
  end

  test "deleting the install deletes its consults" do
    token = register
    neon_answers
    consult(token)
    install = Install.authenticate(token)

    install.forget!

    assert_equal 0, Consult.where(install_id: install.id).count
  end
end
