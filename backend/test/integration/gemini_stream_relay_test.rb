require "test_helper"

class GeminiStreamRelayTest < RelayTestCase
  BODY = { contents: [ { role: "user", parts: [ { text: "my check engine light is on" } ] } ] }.to_json

  PROMPT_S = 0.15

  def event(text) = "data: #{{ text: }.to_json}\n\n"

  def now = Process.clock_gettime(Process::CLOCK_MONOTONIC)

  def answer(*events)
    @gemini.reply do |out|
      out.head(200)
      events.each { out.chunk(it) }
      out.finish
    end
  end

  test "the model leg passes each event on before Gemini sends the next" do
    token = register
    release = Thread::Queue.new
    @gemini.reply do |out|
      out.head(200)
      out.chunk(event("first"))
      release.pop
      out.chunk(event("second"))
      out.finish
    end

    chunks = stream(stream_path(TEXT_MODEL), headers(token), BODY)

    assert_equal "200", chunks.pop(timeout: 5).code
    assert_equal event("first"), chunks.pop(timeout: 5)
    release << :go
    assert_equal event("second"), chunks.pop(timeout: 5)
    assert_equal :done, chunks.pop(timeout: 5)
  end

  test "a small event reaches the phone while Gemini holds the stream open" do
    token = register
    release = Thread::Queue.new
    sent = Thread::Queue.new
    @gemini.reply do |out|
      out.head(200)
      out.chunk(event("first"))
      sent << now
      release.pop
      out.finish
    end

    chunks = stream(stream_path(TEXT_MODEL), headers(token), BODY)
    chunks.pop(timeout: 5)
    first = chunks.pop(timeout: 5)
    arrived = now
    release << :go

    assert_equal event("first"), first
    assert_operator arrived - sent.pop(timeout: 5), :<, PROMPT_S
  end

  test "Gemini gets the request with the key and without the install token" do
    token = register
    answer(event("hi"))

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY)

    assert_equal "200", response.code
    assert_equal "text/event-stream", response["content-type"]
    upstream = @gemini.requests.pop(timeout: 5)
    assert_equal "/v1beta/models/#{TEXT_MODEL}:streamGenerateContent?alt=sse", upstream.target
    assert_equal "test-gemini-key", upstream.headers["x-goog-api-key"]
    assert_nil upstream.headers["authorization"]
    assert_nil upstream.headers["x-otto-turn"]
    assert_equal BODY, upstream.body
  end

  test "a call without a known install token is refused before Gemini hears of it" do
    register
    [ {}, { "Authorization" => "Bearer not-a-token" } ].each do |auth|
      response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), auth.merge("X-Otto-Turn" => "call-1"), BODY)

      assert_equal "401", response.code
    end
    assert @gemini.requests.empty?
  end

  test "rounds of one turn count once against the daily limit" do
    token = register
    2.times do
      answer(event("hi"))
      relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
    end

    assert_equal 1, Install.authenticate(token).turns_on(Date.current)
  end

  test "a turn past the daily limit gets 429 and Gemini hears nothing" do
    token = register
    use_up_today(token)

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "one-too-many"), BODY)

    assert_equal "429", response.code
    assert_equal Rails.configuration.x.daily_turn_limit, response.body.then { JSON.parse(it) }["turns_today"]
    assert @gemini.requests.empty?
  end

  test "the model leg needs a turn id" do
    token = register

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: nil), BODY)

    assert_equal "400", response.code
    assert @gemini.requests.empty?
  end

  test "speech on a turn the model leg counted is relayed without another charge" do
    token = register
    answer(event("hi"))
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
    @gemini.requests.pop(timeout: 5)

    answer(event("audio"))
    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-1"), BODY)

    assert_equal "200", spoken.code
    assert_equal "/v1beta/models/#{SPEECH_MODEL}:streamGenerateContent?alt=sse", @gemini.requests.pop(timeout: 5).target
    assert_equal 1, Install.authenticate(token).turns_on(Date.current)
  end

  test "speech in the old voice model is still relayed for phones on the old app" do
    token = register
    answer(event("audio"))
    spoken = relay(Net::HTTP::Post, stream_path(OLD_SPEECH_MODEL), headers(token, turn: "call-1"), BODY)

    assert_equal "200", spoken.code
    assert_equal "/v1beta/models/#{OLD_SPEECH_MODEL}:streamGenerateContent?alt=sse", @gemini.requests.pop(timeout: 5).target
  end

  test "speech on a turn never counted counts it, so the greeting need not wait for the phone's count" do
    token = register
    answer(event("audio"))
    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-1"), BODY)
    @gemini.requests.pop(timeout: 5)
    counted_late = relay(Net::HTTP::Post, "/usage/turns", headers(token, turn: nil), { turn_id: "call-1" }.to_json)
    answer(event("hi"))
    asked = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)

    assert_equal "200", spoken.code
    assert_equal "200", counted_late.code
    assert_equal "200", asked.code
    assert_equal 1, Install.authenticate(token).turns_on(Date.current)
  end

  test "speech on a new turn past the daily limit gets 429 and Gemini hears nothing" do
    token = register
    use_up_today(token)

    response = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "one-too-many"), BODY)

    assert_equal "429", response.code
    assert @gemini.requests.empty?
  end

  test "speech needs a turn id" do
    token = register

    assert_equal "400", relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: nil), BODY).code
    assert @gemini.requests.empty?
  end

  test "speech for a turn counted more than ten minutes ago is refused" do
    token = register
    answer(event("hi"))
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
    @gemini.requests.pop(timeout: 5)
    UsageTurn.where(turn_id: "call-1").update_all(created_at: 11.minutes.ago, updated_at: 11.minutes.ago)

    assert_equal "403", relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-1"), BODY).code
    assert @gemini.requests.empty?
  end

  test "a later round of the turn keeps its speech open" do
    token = register
    answer(event("hi"))
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
    @gemini.requests.pop(timeout: 5)
    travel 8.minutes
    answer(event("again"))
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
    @gemini.requests.pop(timeout: 5)
    travel 8.minutes

    answer(event("audio"))
    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-1"), BODY)

    assert_equal "200", spoken.code
  end

  test "a question that reuses a stale turn id is answered and spoken" do
    travel_to Time.utc(2026, 12, 12, 12)
    token = register
    answer(event("guess"))
    relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-2"), BODY)
    @gemini.requests.pop(timeout: 5)
    travel 11.minutes

    answer(event("hi"))
    answered = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-2"), BODY)
    @gemini.requests.pop(timeout: 5)
    answer(event("audio"))
    spoken = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-2"), BODY)

    assert_equal [ "200", "200" ], [ answered.code, spoken.code ]
    assert_equal 2, Install.authenticate(token).turns_on(Date.current)
  end

  test "at the daily limit a turn past its requests gets 429 on the model leg and Gemini hears nothing" do
    token = register
    UsageTurn::REQUESTS_PER_TURN.times do
      answer(event("hi"))
      relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)
      @gemini.requests.pop(timeout: 5)
    end
    use_up_today(token)

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token, turn: "call-1"), BODY)

    assert_equal "429", response.code
    assert @gemini.requests.empty?
  end

  test "a chunked body over the cap is refused before Gemini hears of it" do
    uri = URI(backend_url(stream_path(TEXT_MODEL)))
    request = Net::HTTP::Post.new(uri, headers(register).merge("Transfer-Encoding" => "chunked"))
    request.body_stream = StringIO.new("x" * (GeminiRelay::BODY_BYTES + 1))

    response = Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S) { it.request(request) }

    assert_equal "413", response.code
    assert @gemini.requests.empty?
  end

  test "only the allowed models and the SSE form are relayed" do
    token = register
    [ stream_path("gemini-9-ultra"), stream_path(TEXT_MODEL).delete_suffix("?alt=sse"), "/gemini/v1beta/models/#{TEXT_MODEL}:generateContent" ].each do |path|
      assert_equal "404", relay(Net::HTTP::Post, path, headers(token), BODY).code, path
    end
    assert @gemini.requests.empty?
  end

  test "a Gemini error reaches the phone with its status" do
    token = register
    @gemini.reply do |out|
      out.head(503, "application/json")
      out.chunk({ error: { status: "UNAVAILABLE" } }.to_json)
      out.finish
    end

    response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY)

    assert_equal "503", response.code
    assert_match "UNAVAILABLE", response.body
  end

  test "a stream that Gemini cuts short ends in an error, not a clean end" do
    token = register
    @gemini.reply do |out|
      out.head(200)
      out.chunk(event("first"))
      out.cut
    end

    chunks = stream(stream_path(TEXT_MODEL), headers(token), BODY)

    assert_equal "200", chunks.pop(timeout: 5).code
    assert_equal event("first"), chunks.pop(timeout: 5)
    assert_kind_of Exception, chunks.pop(timeout: 10)
  end

  test "an unreachable Gemini is a gateway timeout" do
    token = register
    GeminiUpstream.shared = GeminiUpstream.new(rest: "http://127.0.0.1:1", live: "ws://127.0.0.1:1", key: "test-gemini-key")

    assert_equal "504", relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY).code
  end

  test "warm up opens the connection to Gemini" do
    token = register

    response = relay(Net::HTTP::Head, "/gemini/", headers(token))

    assert_equal "204", response.code
    assert_equal "HEAD", @gemini.requests.pop(timeout: 5).method
  end

  test "warm up keeps a spare connection to Gemini, so a call that runs beside another skips the handshake" do
    token = register

    assert_equal "204", relay(Net::HTTP::Head, "/gemini/", headers(token)).code

    assert eventually { @gemini.connections == 2 }
  end

  test "a call that has to open its own connection to Gemini logs how long that took" do
    token = register
    answer(event("hi"))

    log = capture_log do |io|
      relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY)
      eventually { io.string.include?("gemini_relay") }
    end

    assert_match(/gemini_relay leg=model .*connect_ms=\d+ .*upstream_ms=\d+/, log)
  end

  test "a warm up counts no daily turn" do
    token = register

    assert_no_difference -> { UsageTurn.count } do
      assert_equal "204", relay(Net::HTTP::Head, "/gemini/", headers(token)).code
    end
  end

  test "each relayed call logs its timing and none of its content" do
    token = register
    sentinel = "sentinel-#{SecureRandom.hex(8)}"
    answer(event(sentinel))

    log = capture_log do |io|
      response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), { contents: [ { parts: [ { text: sentinel } ] } ] }.to_json)
      assert_match(/upstream;dur=[\d.]+/, response["server-timing"])
      assert_includes response.body, sentinel
      eventually { io.string.include?("gemini_relay") }
    end

    assert_match(/gemini_relay leg=model .*upstream_ms=\d+ .*first_byte_ms=\d+/, log)
    refute_includes log, sentinel
    refute_includes log, "test-gemini-key"
  end
end
