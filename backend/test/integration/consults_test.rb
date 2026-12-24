require "test_helper"

class ConsultsTest < ServerTestCase
  include ConsultRequests

  KEY = "test-anthropic-consult-key".freeze

  test "a consult sends the car's facts to Claude Opus 5.6 at Anthropic at low effort, with the consult key, and answers without its thinking" do
    token = register
    opus_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal({ "answer" => ANSWER, "reused" => false, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    request = opus_requests.sole
    assert_equal [ "POST", OPUS_PATH ], [ request.method, request.target ]
    sent = JSON.parse(request.body)
    assert_equal "claude-opus-5-6", sent["model"]
    assert_equal({ "effort" => "low" }, sent["output_config"])
    assert_equal "default", sent["fallbacks"]
    assert_operator sent["max_tokens"], :>=, 8_192
    assert_includes sent["system"], "master automotive technician"
    assert_equal [ "user" ], sent["messages"].pluck("role")
    text = sent.dig("messages", 0, "content")
    assert_includes text, "Freeze frame: idle, cold engine."
    assert_includes text, "Why does it shake at idle?"
    headers = { "content-type" => "application/json", "x-api-key" => KEY, "anthropic-version" => "2026-10-21", "anthropic-beta" => "server-side-fallback-2026-07-01" }
    assert_equal headers, request.headers.slice(*headers.keys)
    assert_not_includes [ response.to_hash, response.body ].to_s, KEY
  end

  test "the same codes on the same car reuse the saved answer without calling the model or using a consult" do
    token = register
    opus_answers
    consult(token, codes: %w[P0301 P0171])

    response = consult(token, codes: %w[P0171 P0301], why: "user_asked", question: "Are you sure?")

    assert_equal "200", response.code
    assert_equal({ "answer" => ANSWER, "reused" => true, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    assert_equal 1, opus_requests.size
  end

  test "a saved answer is reused for 7 days and not after" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    opus_answers
    consult(token)
    travel 7.days - 1.minute
    assert_equal true, json(consult(token))["reused"]

    travel 2.minutes
    opus_answers("A fresh look says the vacuum hose.")
    response = consult(token)

    assert_equal "201", response.code
    assert_equal "A fresh look says the vacuum hose.", json(response)["answer"]
  end

  test "a consult older than 7 days loses its answer and car but still counts toward the month's spend" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    opus_answers
    consult(token)
    travel 8.days
    opus_answers("A fresh look says the vacuum hose.")

    consult(token, codes: %w[P0420])

    old = Consult.order(:created_at).first
    assert_equal [ nil, nil, Date.new(2026, 12, 1) ], [ old.answer, old.findings_hmac, old.day ]
    assert_equal 2, Consult.where(day: Date.new(2026, 12, 1).all_month).count
  end

  test "another car or other codes get a consult of their own" do
    token = register
    3.times { opus_answers }

    consult(token)
    other_car = consult(token, car: "GTI")
    other_codes = consult(token, codes: %w[P0420])

    assert_equal [ "201", "201" ], [ other_car.code, other_codes.code ]
    assert_equal 3, opus_requests.size
  end

  def consult_running(token, codes: %w[P0301 P0171], car: "Civic")
    ask = ConsultAsk.new(why: "user_asked", question: "", car:, codes:, facts: "Car: #{car}.")
    Install.authenticate(token).consults.create!(findings_hmac: ask.findings_hmac(Rails.configuration.x.vin_hash_key), why: "user_asked", day: Date.current)
  end

  test "a consult already running on the same car and codes answers in progress, with no second slot or model call" do
    token = register
    consult_running(token)

    response = consult(token, codes: %w[P0171 P0301])

    assert_equal "409", response.code
    assert_equal({ "in_progress" => true, "consults_today" => 1, "daily_consult_limit" => 3 }, json(response))
    assert_empty opus_requests
    assert_equal 1, Install.authenticate(token).consults.count
  end

  test "a consult running on other codes does not hold up a new one" do
    token = register
    consult_running(token, codes: %w[P0420])
    opus_answers

    assert_equal "201", consult(token).code
  end

  test "a consult left unanswered for longer than one can run is no longer in progress, and still counts" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    consult_running(token)
    travel Consult::RUNS_FOR + 1.second
    opus_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal 2, json(response)["consults_today"]
  end

  test "a consult still running counts toward the daily cap" do
    token = register
    2.times { |n| opus_answers; consult(token, codes: [ "P030#{n + 1}" ]) }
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
    2.times { opus_answers }

    consult(token, codes: [], why: "offer_after_pushback")
    response = consult(token, codes: [], why: "offer_after_pushback")

    assert_equal "201", response.code
    assert_equal 2, opus_requests.size
  end

  test "the fourth consult in a day is refused and never reaches the model" do
    token = register
    3.times { opus_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }

    response = consult(token, codes: %w[P0300])

    assert_equal "429", response.code
    assert_equal({ "consults_today" => 3, "daily_consult_limit" => 3 }, json(response))
    assert_equal 3, opus_requests.size
  end

  test "a saved answer still answers at the daily cap" do
    token = register
    3.times { opus_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }

    response = consult(token, codes: %w[P0420])

    assert_equal "200", response.code
    assert_equal true, json(response)["reused"]
  end

  test "the daily cap starts again on a new UTC day" do
    token = register
    travel_to Time.utc(2026, 12, 1, 23)
    3.times { opus_answers }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }
    travel 2.hours
    opus_answers

    assert_equal "201", consult(token, codes: %w[P0300]).code
  end

  test "reasoning that uses every output token with no answer is a failure that counts" do
    token = register
    opus_answers(nil, stop: "max_tokens")

    response = consult(token)

    assert_equal "502", response.code
    assert_equal({ "error" => "the consult model gave no answer" }, json(response))
    assert_equal 1, Install.authenticate(token).consults.count
  end

  test "a reply that holds no whole answer is a failure that counts, since it was paid for" do
    {
      "an answer cut off at the output cap" => -> { opus_answers("It is most likely the", stop: "max_tokens") },
      "an answer that ends for another reason than end_turn" => -> { opus_answers(stop: "pause_turn") },
      "a reply with only reasoning" => -> { opus_answers(nil) },
      "a blank answer" => -> { opus_answers("  \n") },
      "a reply that is not JSON" => -> { vendor_replies("<html>busy</html>") },
      "JSON that is not an object" => -> { vendor_replies("[1, 2]") },
      "a garbled status line" => -> { @anthropic.reply { |out| out.head("garbled", "application/json"); out.finish } }
    }.each do |reply, queue|
      token = Install.register.last
      queue.call

      assert_equal "502", consult(token).code, reply
      assert_equal 1, Install.authenticate(token).consults.count, reply
    end
  end

  test "a refusal by Claude Opus and by the Claude that Anthropic reruns it on is a failure that counts" do
    token = register
    vendor_replies({ type: "message", role: "assistant", model: "claude-opus-4-8", content: [], stop_reason: "refusal", usage: { input_tokens: 812, output_tokens: 0 } }.to_json)

    response = consult(token)

    assert_equal "502", response.code
    assert_equal({ "error" => "the consult model gave no answer" }, json(response))
    assert_equal [ OPUS_PATH ], opus_requests.map(&:target)
    assert_equal [ 1, 1 ], [ Install.authenticate(token).consults.count, ConsultDay.used_on(Date.current) ]
  end

  test "three failed consults use up the day, and the fourth never reaches the model" do
    token = register
    3.times { opus_answers(nil) }
    %w[P0301 P0420 P0171].each { consult(token, codes: [ it ]) }

    response = consult(token, codes: %w[P0300])

    assert_equal "429", response.code
    assert_equal 3, opus_requests.size
  end

  test "an answer that cannot be saved counts, and the same codes can be tried again at once" do
    token = register
    opus_answers("Check\u0000 the coil.")
    opus_answers

    assert_equal [ "500", "201" ], 2.times.map { consult(token).code }
    assert_equal [ 1, 1 ], [ Consult.where(failed: true).count, Consult.answered.count ]
  end

  test "Anthropic dropping the connection is a timeout that counts" do
    token = register
    @anthropic.reply(&:cut)

    response = nil
    log = capture_log { response = consult(token) }

    assert_equal "504", response.code
    assert_equal({ "error" => "the consult model did not answer" }, json(response))
    assert_equal 1, Install.authenticate(token).consults.count
    assert_match(/anthropic_consult model=claude-opus-5-6 status=none total_ms=\d+ failed=EOFError/, log)
  end

  test "a consult that never reached Anthropic is given back" do
    token = register
    closed = TCPServer.new("127.0.0.1", 0).then { |server| server.addr[1].tap { server.close } }
    Rails.configuration.x.anthropic_url = "http://127.0.0.1:#{closed}"

    assert_equal "504", consult(token).code
    assert_equal [ 0, 0 ], [ Install.authenticate(token).consults.count, ConsultDay.used_on(Date.current) ]
  end

  test "a failed consult is not saved for reuse, and the same codes can be tried again at once" do
    token = register
    opus_answers(nil, stop: "max_tokens")
    consult(token)
    opus_answers

    response = consult(token)

    assert_equal "201", response.code
    assert_equal [ ANSWER, 2 ], json(response).values_at("answer", "consults_today")
  end

  test "all installs share one daily cap, which deleting an install does not lower" do
    install, token = Install.register
    opus_answers
    consult(token)
    install.forget!
    ConsultDay.take(Date.current) until ConsultDay.used_up?(Date.current)

    refused = nil
    log = capture_log { refused = consult(Install.register.last) }

    assert_equal ConsultDay::LIMIT, ConsultDay.used_on(Date.current)
    assert_equal "429", refused.code
    assert_equal "all_installs_limit", json(refused)["why"]
    assert_equal 1, opus_requests.size
    assert_equal 0, Consult.count
    assert_match(/consult why=offer_after_codes outcome=all_installs_refused status=429/, log)
  end

  test "a saved answer still answers past the cap of all installs" do
    token = register
    opus_answers
    consult(token)
    ConsultDay.take(Date.current) until ConsultDay.used_up?(Date.current)

    assert_equal "200", consult(token).code
  end

  test "a consult past the few that may run at once is refused, given back, and leaves the server free" do
    token = register
    ConsultRun::ROOM.acquire(ConsultRun::AT_ONCE)

    response = consult(token)

    assert_equal "503", response.code
    assert_equal({ "error" => "too many consults are running" }, json(response))
    assert_equal [ 0, 0 ], [ Install.authenticate(token).consults.count, ConsultDay.used_on(Date.current) ]
    assert_empty opus_requests
  ensure
    ConsultRun::ROOM.release(ConsultRun::AT_ONCE)
  end

  test "a finished consult makes room for the next" do
    2.times { opus_answers }

    2.times { consult(register) }

    assert_equal ConsultRun::AT_ONCE, ConsultRun::ROOM.available_permits
  end

  test "a body that holds a VIN is refused before the model" do
    token = register

    response = consult(token, facts: "Car: Civic, VIN 1HGCM82633A004352.")

    assert_equal "400", response.code
    assert_empty opus_requests
  end

  test "car talk that holds no VIN reaches the model" do
    token = register
    opus_answers

    response = consult(token, question: CarTalk::WITHOUT_A_VIN.join("\n"))

    assert_equal "201", response.code
    assert_equal 1, opus_requests.size
  end

  test "a consult that is not one of the gate's reasons is refused" do
    token = register

    assert_equal "400", consult(token, why: "seemed_hard").code
    assert_equal "400", consult(token, car: "").code
    assert_equal "400", consult(token, codes: [ "not a code" ]).code
    assert_empty opus_requests
  end

  test "a consult without a token is refused" do
    assert_equal "401", consult(nil).code
  end

  test "each consult logs why it ran and how it ended, with no key, car, facts, or answer" do
    token = register
    opus_answers

    log = capture_log { consult(token) }

    assert_match(/consult why=offer_after_codes outcome=reserved status=201/, log)
    [ KEY, "Civic", "Freeze frame", "shake at idle", ANSWER ].each { assert_not_includes log, it }
  end

  test "each consult logs the tokens Claude Opus used" do
    token = register
    opus_answers(usage: { input_tokens: 812, output_tokens: 64, cache_read_input_tokens: 512 })

    log = capture_log { consult(token) }

    assert_match(/anthropic_consult model=claude-opus-5-6 status=200 total_ms=\d+ input_tokens=812 output_tokens=64 cache_read_tokens=512/, log)
  end

  test "the log names the Claude that answered when Anthropic ran the consult again on another one" do
    token = register
    opus_answers(model: "claude-opus-5-5")

    log = capture_log { consult(token) }

    assert_match(/anthropic_consult model=claude-opus-5-5 status=200/, log)
  end

  test "a count Claude Opus left out of its usage logs as zero" do
    token = register
    opus_answers(usage: { input_tokens: 812, output_tokens: 64 })

    log = capture_log { consult(token) }

    assert_match(/anthropic_consult .*input_tokens=812 output_tokens=64 cache_read_tokens=0/, log)
  end

  test "a consult answer with no usage logs its tokens as none" do
    token = register
    opus_answers

    log = capture_log { consult(token) }

    assert_match(/anthropic_consult .*input_tokens=none output_tokens=none cache_read_tokens=none/, log)
  end

  test "deleting the install deletes its consults" do
    token = register
    opus_answers
    consult(token)
    install = Install.authenticate(token)

    install.forget!

    assert_equal 0, Consult.where(install_id: install.id).count
  end
end
