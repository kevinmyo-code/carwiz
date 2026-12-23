require "test_helper"

class CallTranscriptsTest < ActionDispatch::IntegrationTest
  include DeletionRace
  include Incompressible

  RAW_VIN = "1HGCM82633A004352"

  setup do
    travel_to Time.utc(2026, 12, 14, 12)
    @token = register
  end

  def transcript(call_id = "1765700000000", **fields)
    {
      call_id:,
      started_at: "2026-12-14T09:00:00Z",
      length_ms: 95_000,
      app_version: "0.4.1",
      platform: "android",
      tools: [ "read_codes", "car_details" ],
      turns: [
        { who: "user", at_ms: 1_200, text: "What does P0301 mean?", photo: false },
        { who: "user", at_ms: 4_000, text: "", photo: true },
        { who: "otto", at_ms: 2_400, text: "Cylinder 1 is misfiring.", photo: false }
      ]
    }.merge(fields)
  end

  def upload(body = transcript, token: @token)
    post "/call_transcripts", params: body, headers: bearer(token), as: :json
  end

  test "a transcript is stored with its turns and metadata, and no audio field exists" do
    upload

    assert_response :created
    stored = CallTranscript.sole
    sent = transcript.deep_stringify_keys
    assert_equal sent.slice("call_id", "length_ms", "app_version", "platform", "tools", "turns"), stored.attributes.slice(*sent.keys.excluding("started_at"))
    assert_equal Time.utc(2026, 12, 14, 9), stored.started_at
    assert_equal 0, stored.turns_withheld
    assert_in_delta Time.current, stored.uploaded_at, 5
    refute_includes CallTranscript.column_names.join(" "), "audio"
  end

  test "a voice log is stored with its call-time stamps" do
    log = [ { at_ms: 0, line: "call start route=cascade brain=gemini" }, { at_ms: 1_850, line: "tool read_codes args={}" } ]

    upload(transcript(log:))

    assert_response :created
    assert_equal [ log.map(&:stringify_keys), 0 ], [ CallTranscript.sole.log, CallTranscript.sole.log_withheld ]
  end

  CAR = { year: 2019, make: "Volkswagen", model: "Golf GTI", engine_liters: 2.0, fuel: "Gasoline", codes: [ "P0420" ] }.freeze

  test "the car at call start and each tool answer are stored" do
    answers = [ { at_ms: 3_100, tool: "read_freeze_frame", answer: "P0420 frame: rpm 2100, coolant 92 C" } ]

    upload(transcript(car: CAR, tool_answers: answers))

    assert_response :created
    stored = CallTranscript.sole
    assert_equal [ CAR.deep_stringify_keys, answers.map(&:stringify_keys), 0 ], [ stored.car, stored.tool_answers, stored.tool_answers_withheld ]
  end

  test "a transcript from an app that sends no car or tool answers is stored without them" do
    upload

    assert_response :created
    assert_equal [ nil, [], 0 ], [ CallTranscript.sole.car, CallTranscript.sole.tool_answers, CallTranscript.sole.tool_answers_withheld ]
  end

  test "a car with no details known and no scan is stored as sent" do
    blank = CAR.transform_values { nil }

    upload(transcript(car: blank))

    assert_response :created
    assert_equal blank.stringify_keys, CallTranscript.sole.car
  end

  test "a tool answer that holds a VIN is withheld and counted, and the rest are stored" do
    upload(transcript(tool_answers: [
      { at_ms: 1, tool: "save_car_details", answer: "Saved VIN #{RAW_VIN}." },
      { at_ms: 2, tool: "read_freeze_frame", answer: "rpm 2100" }
    ]))

    assert_response :created
    stored = CallTranscript.sole
    assert_equal [ [ "rpm 2100" ], 1 ], [ stored.tool_answers.map { it["answer"] }, stored.tool_answers_withheld ]
    refute_includes stored.attributes.to_json, RAW_VIN
  end

  test "a VIN in the car or in a tool name refuses the whole transcript" do
    [ transcript(car: CAR.merge(model: "GTI #{RAW_VIN}")), transcript(car: CAR.merge(codes: [ RAW_VIN ])),
      transcript(tool_answers: [ { at_ms: 1, tool: RAW_VIN, answer: "ok" } ]) ].each do |body|
      upload(body)
      assert_response :bad_request
    end
    assert_equal 0, CallTranscript.count
  end

  test "a car or tool answer that breaks a rule is refused" do
    [
      transcript(car: CAR.except(:codes)),
      transcript(car: CAR.merge(vin: "x")),
      transcript(car: CAR.merge(year: "2019")),
      transcript(car: CAR.merge(year: 1700)),
      transcript(car: CAR.merge(engine_liters: 40)),
      transcript(car: CAR.merge(fuel: "coal")),
      transcript(car: CAR.merge(make: "a" * (CallTranscriptForm::CAR_TEXT_CHARS + 1))),
      transcript(car: CAR.merge(codes: Array.new(CallTranscriptForm::CODES + 1) { "P0420" })),
      transcript(car: "Golf GTI"),
      transcript(tool_answers: [ { at_ms: 1, tool: "", answer: "ok" } ]),
      transcript(tool_answers: [ { at_ms: 1, tool: "read_freeze_frame", answer: "a" * (CallTranscriptForm::ANSWER_CHARS + 1) } ]),
      transcript(tool_answers: [ { at_ms: 1, tool: "read_freeze_frame" } ]),
      transcript(tool_answers: Array.new(CallTranscriptForm::TOOL_ANSWERS + 1) { { at_ms: 1, tool: "t", answer: "a" } })
    ].each_with_index do |body, n|
      upload(body)
      assert_response :bad_request, n.to_s
    end
    assert_equal 0, CallTranscript.count
  end

  test "a transcript from an app that sends no log is stored with an empty log" do
    upload

    assert_response :created
    assert_equal [ [], 0 ], [ CallTranscript.sole.log, CallTranscript.sole.log_withheld ]
  end

  test "a log line that holds a VIN is withheld and counted, and the rest are stored" do
    upload(transcript(log: [
      { at_ms: 1, line: "vin read #{RAW_VIN}" },
      { at_ms: 2, line: "heard 1HG CM8 2633 A004352" },
      { at_ms: 3, line: "turn end ms=420" }
    ]))

    assert_response :created
    stored = CallTranscript.sole
    assert_equal [ [ "turn end ms=420" ], 2 ], [ stored.log.map { it["line"] }, stored.log_withheld ]
    refute_includes stored.attributes.to_json, RAW_VIN
  end

  test "a full log of the longest lines is stored" do
    upload(transcript(log: Array.new(CallTranscriptForm::LOG_LINES) { { at_ms: it, line: "a" * CallTranscriptForm::LOG_CHARS } }))

    assert_response :created
    assert_equal CallTranscriptForm::LOG_LINES, CallTranscript.sole.log.size
  end

  test "the same call sent twice is stored once, keeps the first copy, and the repeat answers ok" do
    upload

    upload(transcript(tools: [ "other" ]))

    assert_response :ok
    assert_equal [ [ "read_codes", "car_details" ] ], CallTranscript.pluck(:tools)
  end

  test "each install keeps its own call ids" do
    upload

    upload(token: register)

    assert_response :created
    assert_equal 2, CallTranscript.count
  end

  test "the retired turn records route is not found" do
    post "/turn_records", params: { records: [] }, headers: bearer(@token), as: :json

    assert_response :not_found
  end

  test "uploading needs a valid token" do
    post "/call_transcripts", params: transcript, as: :json
    assert_response :unauthorized
    upload(token: "not-a-real-token")
    assert_response :unauthorized
    assert_equal 0, CallTranscript.count
  end

  test "a turn that holds a VIN is withheld and counted, and the rest are stored" do
    upload(transcript(turns: [
      { who: "user", at_ms: 1, text: "My VIN is #{RAW_VIN}.", photo: false },
      { who: "otto", at_ms: 2, text: "It reads 1HG CM8 2633 A004352.", photo: false },
      { who: "otto", at_ms: 3, text: "Thanks.", photo: false }
    ]))

    assert_response :created
    stored = CallTranscript.sole
    assert_equal [ "Thanks." ], stored.turns.map { it["text"] }
    assert_equal 2, stored.turns_withheld
    refute_includes stored.attributes.to_json, RAW_VIN
  end

  test "car talk that holds no VIN is stored in full" do
    turns = CarTalk::WITHOUT_A_VIN.each_with_index.map { |text, at_ms| { who: "user", at_ms:, text:, photo: false } }

    upload(transcript(turns:))

    assert_response :created
    assert_equal [ CarTalk::WITHOUT_A_VIN, 0 ], [ CallTranscript.sole.turns.map { it["text"] }, CallTranscript.sole.turns_withheld ]
  end

  test "a VIN outside the turns refuses the upload" do
    [ transcript(RAW_VIN), transcript(tools: [ RAW_VIN ]), transcript(app_version: RAW_VIN) ].each do |bad|
      upload(bad)

      assert_response :bad_request, bad.inspect
    end
    assert_equal 0, CallTranscript.count
  end

  test "a missing, unknown, or wrong field refuses the upload" do
    turn = { who: "user", at_ms: 1, text: "Hi", photo: false }
    line = { at_ms: 1, line: "turn end" }
    [
      transcript.except(:turns),
      transcript(audio: "AAAA"),
      transcript(vin: RAW_VIN),
      transcript(""),
      transcript("x" * (TurnId::LIMIT + 1)),
      transcript(started_at: "yesterday"),
      transcript(length_ms: -1),
      transcript(length_ms: 1.5),
      transcript(app_version: ""),
      transcript(platform: "web"),
      transcript(tools: [ "" ]),
      transcript(tools: "read_codes"),
      transcript(turns: {}),
      transcript(turns: [ turn.merge(who: "car") ]),
      transcript(turns: [ turn.merge(at_ms: "1") ]),
      transcript(turns: [ turn.merge(text: "a\u0000b") ]),
      transcript(turns: [ turn.merge(photo: true) ]),
      transcript(turns: [ turn.merge(audio: "AAAA") ]),
      transcript(turns: [ turn.except(:photo) ]),
      transcript(turns: [ turn.merge(text: "a" * (CallTranscriptForm::TURN_CHARS + 1)) ]),
      transcript(turns: Array.new(CallTranscriptForm::TURNS + 1) { turn }),
      transcript(log: nil),
      transcript(log: {}),
      transcript(log: [ line.merge(level: "D") ]),
      transcript(log: [ line.except(:at_ms) ]),
      transcript(log: [ line.merge(at_ms: "1") ]),
      transcript(log: [ line.merge(at_ms: -1) ]),
      transcript(log: [ line.merge(at_ms: CallTranscriptForm::LONGEST_MS + 1) ]),
      transcript(log: [ line.merge(line: 7) ]),
      transcript(log: [ line.merge(line: "a\u0000b") ]),
      transcript(log: [ line.merge(line: "a" * (CallTranscriptForm::LOG_CHARS + 1)) ]),
      transcript(log: Array.new(CallTranscriptForm::LOG_LINES + 1) { line })
    ].each do |bad|
      upload(bad)

      assert_response :bad_request, bad.inspect.first(200)
    end
    assert_equal 0, CallTranscript.count
  end

  test "started_at needs a zone, at most nine decimals, and a time from a year ago to a day ahead" do
    {
      "2026-12-14T09:00:00" => :bad_request,
      "2026-12-14 09:00:00Z" => :bad_request,
      "2025-12-14T11:59:00Z" => :bad_request,
      "2026-12-15T12:01:00Z" => :bad_request,
      "300000-01-01T00:00:00Z" => :bad_request,
      "2025-12-14T12:01:00Z" => :created,
      "2026-12-15T11:59:00Z" => :created,
      "2026-12-14T14:00:00+02:00" => :created,
      "2026-12-14T09:00:00.123456789Z" => :created,
      "2026-12-14T09:00:00.1234567891Z" => :bad_request
    }.each_with_index do |(started_at, status), index|
      upload(transcript(index.to_s, started_at:))

      assert_response status, started_at
      assert_match "started_at", response.parsed_body["error"], started_at if status == :bad_request
    end
    assert_equal Time.utc(2026, 12, 14, 12), CallTranscript.find_by!(call_id: "7").started_at
  end

  test "an install may upload 50 transcripts a day, the 51st is refused until the next UTC day, and a repeat still answers ok" do
    50.times { upload(transcript("call-#{it}")) }
    assert_response :created

    upload(transcript("call-50"))

    assert_response :too_many_requests
    assert_equal({ "transcripts_today" => 50, "daily_transcript_limit" => 50 }, response.parsed_body)
    assert_equal 50, CallTranscript.count
    upload(transcript("call-0"))
    assert_response :ok

    travel_to Time.utc(2026, 12, 15, 0, 1)
    upload(transcript("call-50"))
    assert_response :created
  end

  test "once all installs together store 2,000 transcripts in a UTC day, a new one is refused with 429 so the phone retries later, and a repeat still answers ok" do
    upload(transcript("kept"))
    others = Array.new(40) { Install.register.first }
    now = Time.current
    CallTranscript.insert_all(Array.new(1_999) do |n|
      { install_id: others[n % 40].id, call_id: "other-#{n}", turns: [], turns_withheld: 0, tools: [], started_at: now, length_ms: 1_000,
        app_version: "0.4.1", platform: "android", uploaded_at: now }
    end)

    upload(transcript("one-too-many"))

    assert_response :too_many_requests
    assert_equal "all_installs_limit", response.parsed_body["why"]
    assert_equal 2_000, CallTranscript.count
    upload(transcript("kept"))
    assert_response :ok

    travel_to Time.utc(2026, 12, 15, 0, 1)
    upload(transcript("one-too-many"))
    assert_response :created
  end

  test "once all installs together fill a UTC day's bytes, as Postgres keeps them, a new transcript is refused and a repeat still answers ok" do
    said = ->(*texts) { { turns: texts.each_with_index.map { |text, at_ms| { who: "user", at_ms:, text:, photo: false } } } }
    stub_const(CallTranscript, :ALL_INSTALLS_DAILY_BYTES, 60.kilobytes) do
      upload(transcript("repeats-itself", **said[*[ "a" * 20_000 ] * 4]))
      upload(transcript("fills-the-day", **said[*Array.new(4) { incompressible(10_000) }]), token: register)
      assert_response :created

      upload(transcript("one-too-many"))

      assert_response :too_many_requests
      assert_equal({ "why" => "all_installs_limit", "all_installs_daily_transcript_limit" => 2_000, "all_installs_daily_transcript_bytes" => 60.kilobytes }, response.parsed_body)
      upload(transcript("repeats-itself"))
      assert_response :ok

      travel_to Time.utc(2026, 12, 15, 0, 1)
      upload(transcript("one-too-many"))
      assert_response :created
    end
  end

  test "one install's daily transcript cap leaves another install free" do
    50.times { upload(transcript("call-#{it}")) }

    upload(token: register)

    assert_response :created
  end

  test "deleting every transcript removes only this install's and answers no content each time" do
    upload
    upload(transcript("1765700000001"))
    other = register
    upload(token: other)

    2.times do
      delete "/call_transcripts", headers: bearer(@token)
      assert_response :no_content
    end

    assert_equal [ Install.authenticate(other).id ], CallTranscript.pluck(:install_id)
    get "/install", headers: bearer(@token)
    assert_response :ok
  end

  test "deleting one call removes only that call, and a call that is not there still answers no content" do
    upload
    upload(transcript("1765700000001"))
    other = register
    upload(token: other)

    delete "/call_transcripts/1765700000000", headers: bearer(@token)
    assert_response :no_content
    delete "/call_transcripts/1765700000000", headers: bearer(@token)
    assert_response :no_content

    assert_equal [ "1765700000001", "1765700000000" ].sort, CallTranscript.pluck(:call_id).sort
    assert_equal [ "1765700000001" ], Install.authenticate(@token).call_transcripts.pluck(:call_id)
  end

  test "deleting needs a valid token and deletes nothing without one" do
    upload

    delete "/call_transcripts"
    assert_response :unauthorized
    delete "/call_transcripts/1765700000000", headers: bearer("not-a-real-token")
    assert_response :unauthorized

    assert_equal 1, CallTranscript.count
  end

  test "Delete my data deletes the install's transcripts" do
    upload

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal 0, CallTranscript.count
  end

  test "an upload whose install is deleted before it writes gets unauthorized and leaves no row" do
    deleted_after_authentication { upload }

    assert_response :unauthorized
    assert_equal 0, CallTranscript.count
  end

  def logged
    log = StringIO.new
    capture = ActiveSupport::Logger.new(log, level: :info)
    Rails.logger.broadcast_to(capture)
    yield
    log.string
  ensure
    Rails.logger.stop_broadcasting_to(capture)
  end

  test "transcript words and log lines stay out of the request log" do
    log = logged do
      upload(transcript(turns: [ { who: "user", at_ms: 1, text: "sentinel-7c1f", photo: false } ], log: [ { at_ms: 1, line: "sentinel-9d2e" } ]))
    end

    assert_response :created
    refute_match "sentinel-7c1f", log
    refute_match "sentinel-9d2e", log
    assert_match "call_transcript stored", log
  end

  test "a body sent as a list stays out of the request log" do
    log = logged do
      post "/call_transcripts", params: [ { at_ms: 1, line: "sentinel-9d2e" } ].to_json, headers: bearer(@token).merge("Content-Type" => "application/json")
    end

    assert_response :bad_request
    refute_match "sentinel-9d2e", log
  end

  test "a raw VIN stays out of the request log, under any name, stored or refused" do
    log = logged do
      upload(transcript(note: "VIN #{RAW_VIN}"))
      post "/call_transcripts?vin=#{RAW_VIN}&note=#{RAW_VIN}", params: transcript, headers: bearer(@token), as: :json
      post "/call_transcripts", params: %({"call_id": "#{RAW_VIN}"), headers: bearer(@token).merge("Content-Type" => "application/json", "Accept" => "application/json")
    end

    assert_equal 1, CallTranscript.count
    refute_includes log, RAW_VIN
  end

  test "a body over the body cap is refused before it is parsed" do
    post "/call_transcripts", params: "x" * (RequestBodyLimit::BODY_BYTES + 1), headers: bearer(@token).merge("Content-Type" => "application/json")

    assert_response :content_too_large
    assert_equal 0, CallTranscript.count
  end
end
