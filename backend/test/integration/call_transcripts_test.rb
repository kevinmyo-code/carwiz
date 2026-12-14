require "test_helper"

class CallTranscriptsTest < ActionDispatch::IntegrationTest
  include DeletionRace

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
      transcript(turns: Array.new(CallTranscriptForm::TURNS + 1) { turn })
    ].each do |bad|
      upload(bad)

      assert_response :bad_request, bad.inspect.first(200)
    end
    assert_equal 0, CallTranscript.count
  end

  test "started_at needs a zone and a time from a year ago to a day ahead" do
    {
      "2026-12-14T09:00:00" => :bad_request,
      "2026-12-14 09:00:00Z" => :bad_request,
      "2025-12-14T11:59:00Z" => :bad_request,
      "2026-12-15T12:01:00Z" => :bad_request,
      "300000-01-01T00:00:00Z" => :bad_request,
      "2025-12-14T12:01:00Z" => :created,
      "2026-12-15T11:59:00Z" => :created,
      "2026-12-14T14:00:00+02:00" => :created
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

  test "transcript words stay out of the request log" do
    log = StringIO.new
    capture = ActiveSupport::Logger.new(log, level: :info)
    Rails.logger.broadcast_to(capture)
    upload(transcript(turns: [ { who: "user", at_ms: 1, text: "sentinel-7c1f", photo: false } ]))
    Rails.logger.stop_broadcasting_to(capture)

    assert_response :created
    refute_match "sentinel-7c1f", log.string
    assert_match "call_transcript stored", log.string
  end
end
