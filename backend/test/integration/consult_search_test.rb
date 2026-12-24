require "test_helper"

class ConsultSearchTest < ServerTestCase
  include ConsultRequests

  TALK = [ { who: "owner", said: "It shakes when it is cold." } ].freeze
  QUERY = "2012 VW GTI rough idle when cold published case".freeze
  PREAMBLE = { type: "text", text: "I'll search for a published case." }.freeze
  SEARCH = { type: "server_tool_use", id: "srvtoolu_1", name: "web_search", input: { query: QUERY } }.freeze
  FOUND = { type: "web_search_tool_result", tool_use_id: "srvtoolu_1", content: [ { type: "web_search_result", url: "https://magazine.example/case", title: "Cold rough idle", encrypted_content: "Eq==" } ] }.freeze
  SEARCH_FAILED = { type: "web_search_tool_result", tool_use_id: "srvtoolu_1", content: { type: "web_search_tool_result_error", error_code: "unavailable" } }.freeze

  setup { @token = register }

  def deeper = consult(@token, talk: TALK)

  def cited(url, title = "Cold rough idle") = { type: "web_search_result_location", url:, title:, encrypted_index: "Eo==", cited_text: "The valve was stuck open." }

  def said(text, *citations) = { type: "text", text:, citations: citations.presence }.compact

  def sources_of(*citations)
    opus_replies([ said("Test the valve.", *citations) ])
    json(consult(Install.register.last, talk: TALK))["sources"]
  end

  test "the answer is what Claude says after its last search, joined as written, with the pages it cites" do
    opus_replies([
      PREAMBLE, SEARCH, FOUND, said("One more look."), SEARCH.merge(id: "srvtoolu_2"), FOUND.merge(tool_use_id: "srvtoolu_2"),
      said("A repair magazine had this car: "), said("the purge valve stuck open", cited("https://magazine.example/case")), said(". Clamp its hose.")
    ])

    response = deeper

    assert_equal "201", response.code
    assert_equal "A repair magazine had this car: the purge valve stuck open. Clamp its hose.", json(response)["answer"]
    assert_equal [ { "title" => "Cold rough idle", "url" => "https://magazine.example/case" } ], json(response)["sources"]
  end

  test "a page cited only before the last search is not a source" do
    opus_replies([ said("Maybe this.", cited("https://old.example/a")), SEARCH, FOUND, said("Test the valve.") ])

    assert_equal [], json(deeper)["sources"]
  end

  test "sources are the first 3 pages, each once" do
    pages = %w[a b a c d].map { cited("https://forum.example/#{it}", it) }

    assert_equal %w[a b c], sources_of(*pages).pluck("title")
  end

  test "only an https page is a source" do
    broken = [ "http://forum.example/a", "javascript:alert(1)", "https://", "https://bad host/", "", nil, 7 ].map { cited(it) }

    assert_equal [ "https://forum.example/ok" ], sources_of(*broken, { type: "char_location", url: "https://forum.example/no" }, "no", cited("https://forum.example/ok")).pluck("url")
  end

  test "a long title is cut, and a page with no title goes by its host" do
    long, *nameless = sources_of(cited("https://forum.example/1", "hot start " * 40), cited("https://forum.example/2", " \n"), cited("https://magazine.example/3", nil)).pluck("title")

    assert_operator long.length, :<=, 120
    assert_match(/\Ahot start hot.*…\z/, long)
    assert_equal %w[forum.example magazine.example], nameless
  end

  test "a search that fails still gives the answer" do
    opus_replies([ PREAMBLE, SEARCH, SEARCH_FAILED, said("Test the purge valve first.") ])

    response = deeper

    assert_equal [ "201", "Test the purge valve first.", [] ], [ response.code, *json(response).values_at("answer", "sources") ]
  end

  def refuses(message) = vendor_replies({ type: "error", error: { type: "invalid_request_error", message: } }.to_json, status: 400)

  test "with web search switched off at Anthropic, Claude answers from the talk without it" do
    refuses("Web search is not enabled for this organization.")
    opus_replies([ said("Test the purge valve first.") ])

    response = deeper

    assert_equal [ "201", "Test the purge valve first.", [] ], [ response.code, *json(response).values_at("answer", "sources") ]
    first, second = opus_requests.map { JSON.parse(it.body) }
    assert_equal first.except("tools", "system"), second.except("system")
    assert_equal "#{first["system"]} #{WebSearch::WITHOUT}", second["system"]
    assert_equal 1, ConsultDay.used_on(Date.current)
  end

  test "any other refusal goes to Gemini at once" do
    refuses("max_tokens is too large.")
    vendor_replies({ candidates: [ { content: { role: "model", parts: [ { text: "The hose." } ] }, finishReason: "STOP" } ] }.to_json)

    assert_equal "The hose.", json(deeper)["answer"]
    assert_equal 2, opus_requests.size
  end

  test "a reply that ends on its search has no answer" do
    opus_replies([ PREAMBLE, SEARCH, FOUND ])

    assert_equal "502", deeper.code
  end

  test "a paused answer is sent back as it came, once, and the rest completes it" do
    thought = { type: "thinking", thinking: "Look it up.", signature: "c2ln" }
    opus_replies([ thought, PREAMBLE, SEARCH ], stop: "pause_turn")
    opus_replies([ FOUND, said("Test the valve.", cited("https://magazine.example/case")) ])

    response = deeper

    assert_equal [ "201", "Test the valve." ], [ response.code, json(response)["answer"] ]
    assert_equal [ "https://magazine.example/case" ], json(response)["sources"].pluck("url")
    first, second = opus_requests.map { JSON.parse(it.body) }
    assert_equal first.except("messages"), second.except("messages")
    assert_equal [ *first["messages"], { "role" => "assistant", "content" => [ thought, PREAMBLE, SEARCH ].map(&:deep_stringify_keys) } ], second["messages"]
  end

  test "words after the last search of a paused answer are kept" do
    opus_replies([ SEARCH, FOUND, said("Test the valve.") ], stop: "pause_turn")
    opus_replies([ said(" Then the pump.") ])

    assert_equal "Test the valve. Then the pump.", json(deeper)["answer"]
  end

  test "an answer that pauses twice is a failure that counts" do
    2.times { opus_replies([ SEARCH ], stop: "pause_turn") }

    assert_equal "502", deeper.code
    assert_equal 2, opus_requests.size
    assert_equal 1, ConsultDay.used_on(Date.current)
  end

  test "a paused answer that Anthropic then refuses counts, since the first part was paid for" do
    opus_replies([ SEARCH ], stop: "pause_turn")
    vendor_replies({ type: "error", error: { type: "overloaded_error", message: "Overloaded" } }.to_json, status: 529)

    assert_equal "502", deeper.code
    assert_equal 1, ConsultDay.used_on(Date.current)
  end

  def ask = ConsultAsk.parse({ "why" => "user_asked", "question" => "", "car" => "GTI", "codes" => [], "facts" => "The facts.", "talk" => [] })

  test "an answer that pauses with no time left is a failure, and is not sent back" do
    opus_replies([ SEARCH ], stop: "pause_turn")

    assert_raises(OpusConsult::NoAnswer) { ConsultRun.new(ask, within_s: OpusConsult::OPEN_TIMEOUT_S).answer }
    assert_equal 1, opus_requests.size
  end

  test "the whole consult, a continuation included, ends when its time is up" do
    opus_replies([ SEARCH ], stop: "pause_turn")
    @gemini.reply { sleep }
    started = Process.clock_gettime(Process::CLOCK_MONOTONIC)

    assert_raises(Net::ReadTimeout) { ConsultRun.new(ask, within_s: OpusConsult::OPEN_TIMEOUT_S + 1).answer }
    assert_in_delta 6, Process.clock_gettime(Process::CLOCK_MONOTONIC) - started, 0.9
  end

  test "with a talk, Rails waits longer and still gives up before the phone does" do
    phone = Rails.root.join("../shared/voice/src/commonMain/kotlin/app/otto/voice/VendorWait.kt").read[/CONSULT_TIMEOUT_MS = ([\d_]+)L/, 1].delete("_").to_i / 1_000

    assert_equal [ 45, 52 ], [ OpusConsult::READ_WITH_TALK_TIMEOUT_S, ConsultRun::ANSWER_WITH_TALK_WITHIN_S ]
    assert_operator OpusConsult::OPEN_TIMEOUT_S + OpusConsult::READ_WITH_TALK_TIMEOUT_S, :<=, ConsultRun::ANSWER_WITH_TALK_WITHIN_S
    assert_operator ConsultRun::ANSWER_WITH_TALK_WITHIN_S, :<, phone
    assert_operator Consult::RUNS_FOR, :>, ConsultRun::ANSWER_WITH_TALK_WITHIN_S
  end

  test "the log counts the searches and never holds what was searched or found" do
    opus_replies([ PREAMBLE, SEARCH, FOUND, said("Test the valve.", cited("https://magazine.example/case")) ], usage: { input_tokens: 9_000, output_tokens: 400, server_tool_use: { web_search_requests: 1 } })

    log = capture_log { deeper }

    assert_match(/anthropic_consult .*input_tokens=9000 output_tokens=400 cache_read_tokens=0 searches=1/, log)
    [ QUERY, "GTI", "magazine.example", "Cold rough idle" ].each { assert_not_includes log, it }
  end
end
