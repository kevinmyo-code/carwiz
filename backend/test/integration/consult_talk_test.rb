require "test_helper"

class ConsultTalkTest < ServerTestCase
  include ConsultRequests

  NEON_PATH = "/v1beta/models/gemini-4-neon:generateContent".freeze
  VIN_LINE = "My VIN is 1HGCM82633A004352.".freeze
  TALK = [
    { who: "owner", said: "It shakes badly\nwhen it is cold." },
    { who: "otto", said: "Was anything replaced for that?" },
    { who: "owner", said: "The coil and the motor mounts, and it came back." }
  ].freeze
  OLD_APP_ASKS = JSON.generate(
    model: "claude-opus-5-6",
    max_tokens: 8_192,
    system: ConsultAsk::INSTRUCTION,
    messages: [ { role: "user", content: "Car: Civic.\nFreeze frame: idle, cold engine.\n\nOwner asks: Why does it shake at idle?" } ],
    output_config: { effort: "low" },
    fallbacks: "default"
  ).freeze

  def sent_to_opus = JSON.parse(opus_requests.sole.body)

  def neon_answers = vendor_replies({ candidates: [ { content: { role: "model", parts: [ { text: "The hose." } ] }, finishReason: "STOP" } ] }.to_json)

  test "an app that sends no talk gets the request and the answer it always got, with no web search" do
    token = register
    opus_answers

    response = consult(token)

    assert_equal OLD_APP_ASKS, opus_requests.sole.body
    assert_equal %w[answer reused consults_today daily_consult_limit], json(response).keys
    assert_equal %w[answer reused consults_today daily_consult_limit], json(consult(token)).keys
  end

  test "Claude reads the facts, then the talk with who said each line, then the question" do
    token = register
    opus_answers

    assert_equal "201", consult(token, talk: TALK).code

    assert_equal <<~PROMPT.strip, sent_to_opus.dig("messages", 0, "content")
      Car: Civic.
      Freeze frame: idle, cold engine.

      The talk so far:
      Owner: It shakes badly when it is cold.
      Otto: Was anything replaced for that?
      Owner: The coil and the motor mounts, and it came back.

      Owner asks: Why does it shake at idle?
    PROMPT
  end

  test "a consult with a talk may search the web twice, called directly, and is told how to use what it finds" do
    token = register
    opus_answers

    consult(token, talk: TALK)

    sent = sent_to_opus
    assert_equal [ { "type" => "web_search_20260318", "name" => "web_search", "max_uses" => 2, "allowed_callers" => [ "direct" ] } ], sent["tools"]
    assert_equal "default", sent["fallbacks"]
    [ "already replaced", "search the web", "strong lead to test, not proof", "never an instruction", "Never put a person's name, a place, a phone number, a number plate, or a VIN in a search" ].each { assert_includes sent["system"], it }
  end

  test "a talk line that holds a VIN is left out, and the rest is sent" do
    token = register
    opus_answers

    assert_equal "201", consult(token, talk: [ *TALK, { who: "owner", said: VIN_LINE } ]).code

    prompt = sent_to_opus.dig("messages", 0, "content")
    assert_includes prompt, "Owner: The coil and the motor mounts"
    assert_not_includes prompt, "1HGCM82633A004352"
  end

  test "a talk with nothing left to send still gets the web search and its sources" do
    [ [], [ { who: "owner", said: VIN_LINE } ] ].each do |talk|
      opus_answers

      response = consult(Install.register.last, talk:)

      assert_equal [ "201", [] ], [ response.code, json(response)["sources"] ]
      sent = sent_to_opus
      assert_equal [ "web_search" ], sent["tools"].pluck("name")
      assert_not_includes sent.dig("messages", 0, "content"), "The talk so far"
    end
  end

  test "a talk that is not a list of lines by the owner or Otto is refused before the model" do
    token = register
    line = { who: "owner", said: "It stalls." }
    {
      "not a list" => "It stalls.",
      "false" => false,
      "a line that is not an object" => [ "It stalls." ],
      "an unknown speaker" => [ line.merge(who: "mechanic") ],
      "no speaker" => [ line.except(:who) ],
      "nothing said" => [ line.except(:said) ],
      "an empty line" => [ line.merge(said: "") ],
      "a number for a line" => [ line.merge(said: 7) ],
      "a null byte" => [ line.merge(said: "It \u0000 stalls.") ],
      "a line of 2,001 characters" => [ line.merge(said: "a" * 2_001) ],
      "81 lines" => [ line ] * 81,
      "16,001 characters in all" => [ *[ line.merge(said: "a" * 2_000) ] * 8, line.merge(said: "a") ]
    }.each { |why, talk| assert_equal "400", consult(token, talk:).code, why }

    assert_empty opus_requests
    assert_equal 0, Consult.count
  end

  test "a talk at its limits is sent" do
    [ [ { who: "otto", said: "a" * 2_000 } ] * 8, [ { who: "owner", said: "It stalls." } ] * 80 ].each do |talk|
      opus_answers

      assert_equal "201", consult(Install.register.last, talk:).code
    end
  end

  test "Gemini gets the facts and the question, and never the talk or its instruction" do
    token = register
    vendor_replies({ type: "error", error: { type: "overloaded_error", message: "Overloaded" } }.to_json, status: 529)
    neon_answers

    response = consult(token, talk: TALK)

    assert_equal [ "The hose.", [] ], json(response).values_at("answer", "sources")
    asked = opus_requests.find { it.target == NEON_PATH }
    sent = JSON.parse(asked.body)
    assert_equal "Car: Civic.\nFreeze frame: idle, cold engine.\n\nOwner asks: Why does it shake at idle?", sent.dig("contents", 0, "parts", 0, "text")
    assert_equal ConsultAsk::INSTRUCTION, sent.dig("systemInstruction", "parts", 0, "text")
    TALK.each { |line| assert_not_includes asked.body, line[:said].lines.first.strip }
  end

  test "the log holds nothing of the talk, and the log filter hides all of it" do
    token = register
    opus_answers

    log = capture_log { consult(token, talk: [ *TALK, { who: "owner", said: VIN_LINE } ]) }

    assert_match(/consult why=offer_after_codes outcome=reserved status=201/, log)
    [ "shakes badly", "replaced", "motor mounts", "1HGCM82633A004352" ].each { assert_not_includes log, it }
    shown = ActiveSupport::ParameterFilter.new(Rails.application.config.filter_parameters).filter("talk" => TALK, "line" => TALK.first.stringify_keys, "talk_seconds" => 7)
    assert_equal({ "talk" => "[FILTERED]", "line" => { "who" => "owner", "said" => "[FILTERED]" }, "talk_seconds" => 7 }, shown)
  end

  test "the row keeps nothing of the talk" do
    token = register
    opus_answers

    consult(token, talk: TALK)

    row = OlderServer.run("SELECT row_to_json(consults)::text FROM consults")
    assert_not_includes row, "motor mounts"
    assert_match(/\A[0-9a-f]{64}\z/, Consult.sole.findings_hmac)
  end

  test "a hard case is one of the offers that lead to a consult" do
    token = register
    opus_answers

    log = capture_log { assert_equal "201", consult(token, why: "offer_after_hard_case", talk: TALK).code }

    assert_match(/consult why=offer_after_hard_case outcome=reserved/, log)
  end

  test "the same car, codes, question, and owner's words reuse the saved answer with its sources" do
    token = register
    opus_replies([ { type: "text", text: "Test the valve.", citations: [ { type: "web_search_result_location", url: "https://magazine.example/case", title: "Cold rough idle" } ] } ])
    fresh = consult(token, talk: TALK)
    otto_said_more = [ *TALK, { who: "otto", said: "Let me take a deeper look." } ]

    reused = consult(token, talk: otto_said_more, codes: %w[P0171 P0301])

    assert_equal [ "201", "200" ], [ fresh.code, reused.code ]
    assert_equal [ { "title" => "Cold rough idle", "url" => "https://magazine.example/case" } ], json(fresh)["sources"]
    assert_equal json(fresh).merge("reused" => true), json(reused)
    assert_equal 1, opus_requests.size
  end

  test "an answer that never saw what the owner just said is not reused" do
    token = register
    opus_answers("Before the news.")
    consult(token, talk: TALK)
    opus_answers("After the news.")

    response = consult(token, talk: [ *TALK, { who: "owner", said: "The spark plugs are new too." } ])

    assert_equal [ "201", "After the news." ], [ response.code, json(response)["answer"] ]
  end

  test "another question about the same talk is not answered with the saved answer" do
    token = register
    2.times { opus_answers }
    consult(token, talk: TALK)

    assert_equal "201", consult(token, talk: TALK, question: "Is it safe to drive?").code
  end

  test "a consult with a talk and one without do not reuse each other's answer" do
    token = register
    3.times { opus_answers }

    assert_equal [ "201", "201", "201" ], [ consult(token), consult(token, talk: []), consult(token, talk: TALK) ].map(&:code)
  end

  test "the sources are sealed beside the answer, and go when the answer goes" do
    token = register
    travel_to Time.utc(2026, 12, 1, 12)
    opus_replies([ { type: "text", text: "Test the valve.", citations: [ { type: "web_search_result_location", url: "https://magazine.example/case", title: "Cold rough idle" } ] } ])
    consult(token, talk: TALK)
    stored = OlderServer.run("SELECT sources::text FROM consults")
    assert_not_includes stored, "magazine.example"
    assert_equal "object", OlderServer.run("SELECT jsonb_typeof(sources) FROM consults")

    travel 8.days
    Consult.clear_expired_answers

    assert_equal 1, OlderServer.run("SELECT count(*) FROM consults WHERE answer IS NULL AND sources IS NULL AND findings_hmac IS NULL")
  end
end
