require "test_helper"

class TurnRecordsTest < ActionDispatch::IntegrationTest
  RAW_VIN = "1HGCM82633A004352"

  setup { @token = register }

  def record(turn_id, **fields)
    {
      turn_id:,
      user_text: "What does P0301 mean?",
      otto_text: "Cylinder 1 is misfiring.",
      tool_calls: [ { name: "read_codes", arguments: { fresh: true }, result: { codes: [ "P0301" ] } } ],
      step_ms: { end_of_turn: 180, first_token: 420, first_audio: 610 },
      model: "gemini-flash",
      prompt_version: "otto-1",
      vin: RAW_VIN
    }.merge(fields)
  end

  def vin_hmac(vin) = OpenSSL::HMAC.hexdigest("SHA256", Rails.configuration.x.vin_hash_key, vin)

  def record_of_bytes(turn_id, bytes)
    padding = bytes - JSON.generate(record(turn_id, user_text: "")).bytesize
    record(turn_id, user_text: "a" * padding)
  end

  def upload(records, token: @token)
    post "/turn_records", params: { records: }, headers: bearer(token), as: :json
  end

  test "a batch is stored with every field" do
    upload([ record("turn-1"), record("turn-2", vin: nil), record("turn-3").except(:vin) ])

    assert_response :created
    assert_equal({ "stored" => 3, "repeated" => 0 }, response.parsed_body)
    sent = record("turn-1").except(:vin).deep_stringify_keys
    assert_equal sent, TurnRecord.find_by!(turn_id: "turn-1").attributes.slice(*sent.keys)
    assert_nil TurnRecord.find_by!(turn_id: "turn-2").vin_hmac
    assert_nil TurnRecord.find_by!(turn_id: "turn-3").vin_hmac
  end

  test "the VIN is stored only as its HMAC-SHA256 under the server key" do
    upload([ record("turn-1") ])

    stored = TurnRecord.find_by!(turn_id: "turn-1")
    assert_equal vin_hmac(RAW_VIN), stored.vin_hmac
    refute_equal Digest::SHA256.hexdigest(RAW_VIN), stored.vin_hmac
    refute_includes stored.attributes.to_json, RAW_VIN
  end

  test "car talk that holds no VIN is stored" do
    upload([ record("turn-1", user_text: CarTalk::WITHOUT_A_VIN.join("\n")) ])

    assert_response :created
  end

  test "the same turn sent twice is stored once and keeps the first copy" do
    upload([ record("turn-1") ])

    upload([ record("turn-1", otto_text: "A second answer.") ])

    assert_response :created
    assert_equal({ "stored" => 0, "repeated" => 1 }, response.parsed_body)
    assert_equal [ "Cylinder 1 is misfiring." ], TurnRecord.where(turn_id: "turn-1").pluck(:otto_text)
  end

  test "a turn repeated inside one batch is stored once" do
    upload([ record("turn-1"), record("turn-1") ])

    assert_response :created
    assert_equal({ "stored" => 1, "repeated" => 1 }, response.parsed_body)
    assert_equal 1, TurnRecord.count
  end

  test "each install keeps its own turn ids" do
    upload([ record("turn-1") ])

    upload([ record("turn-1") ], token: register)

    assert_equal({ "stored" => 1, "repeated" => 0 }, response.parsed_body)
    assert_equal 2, TurnRecord.where(turn_id: "turn-1").count
  end

  test "one bad record refuses the whole batch" do
    upload([ record("good"), record("bad", model: 5) ])

    assert_response :bad_request
    assert_match "records[1].model", response.parsed_body["error"]
    assert_equal 0, TurnRecord.count
  end

  test "a VIN that is not 17 VIN characters is refused" do
    [ RAW_VIN.downcase, RAW_VIN[0, 16], "#{RAW_VIN}1", RAW_VIN.sub("A", "I"), RAW_VIN.sub("A", "O"),
      RAW_VIN.sub("A", "Q"), "", 1234, [ RAW_VIN ] ].each do |vin|
      upload([ record("turn-1", vin:) ])

      assert_response :bad_request, vin.inspect
      assert_match "records[0].vin", response.parsed_body["error"]
    end
    assert_equal 0, TurnRecord.count
  end

  test "a VIN hash sent by the phone is refused" do
    [
      record("turn-1", vin_sha256: Digest::SHA256.hexdigest(RAW_VIN)),
      record("turn-1", vin: nil, vin_hmac: vin_hmac(RAW_VIN))
    ].each do |bad|
      upload([ bad ])

      assert_response :bad_request
      assert_match "unknown fields", response.parsed_body["error"]
    end
    assert_equal 0, TurnRecord.count
  end

  test "a record that holds a VIN outside the vin field is refused" do
    [
      record("turn-1", user_text: "My VIN is #{RAW_VIN}."),
      record("turn-1", user_text: "My VIN is\n#{RAW_VIN}"),
      record("turn-1", vin: nil, otto_text: "Your VIN reads #{RAW_VIN.downcase}."),
      record("turn-1", tool_calls: [ { name: "read_vin", arguments: {}, result: { vin: RAW_VIN } } ]),
      record("turn-1", tool_calls: [ { name: "decode", arguments: { RAW_VIN => true }, result: nil } ]),
      record("turn-1", step_ms: { RAW_VIN => 1 }),
      record("turn_#{RAW_VIN}")
    ].each do |bad|
      upload([ bad ])

      assert_response :bad_request, bad.inspect
      assert_equal "records[0] holds a VIN outside the vin field", response.parsed_body["error"]
    end
    assert_equal 0, TurnRecord.count
  end

  test "a longer code that contains VIN characters is not taken for a VIN" do
    upload([ record("turn-1", tool_calls: [ { name: "lookup", arguments: {}, result: { id: vin_hmac(RAW_VIN) } } ]) ])

    assert_response :created
  end

  test "a long number is not taken for a VIN" do
    numbers = [ 0.30000000000000004, 12345678901234567, 1.2345678901234567e-5 ]
    upload([ record("turn-1", user_text: "Readings #{numbers.join(" and ")}",
      tool_calls: [ { name: "read_pids", arguments: {}, result: numbers } ]) ])

    assert_response :created
  end

  test "a missing, wrong, or unstorable field refuses the batch" do
    [
      record("turn-1").except(:model),
      record(""),
      record("x" * (TurnId::LIMIT + 1)),
      record(7),
      record("turn-\u0000"),
      record("turn-1", user_text: nil),
      record("turn-1", otto_text: [ "a" ]),
      record("turn-1", user_text: "a\u0000b"),
      record("turn-1", tool_calls: {}),
      record("turn-1", tool_calls: [ { name: "read_codes" } ]),
      record("turn-1", tool_calls: [ { name: "read_codes", arguments: [], result: nil } ]),
      record("turn-1", tool_calls: [ { name: "", arguments: {}, result: nil } ]),
      record("turn-1", tool_calls: [ { name: "read_codes", arguments: { "q\u0000" => 1 }, result: nil } ]),
      record("turn-1", tool_calls: [ { name: "read_codes", arguments: {}, result: [ "a\u0000" ] } ]),
      record("turn-1", step_ms: []),
      record("turn-1", step_ms: { first_audio: -1 }),
      record("turn-1", step_ms: { first_audio: 1.5 }),
      record("turn-1", step_ms: { first_audio: "610" }),
      record("turn-1", model: ""),
      record("turn-1", prompt_version: nil),
      record("turn-1", user_text: "x" * TurnRecordBatch::RECORD_BYTES)
    ].each do |bad|
      upload([ bad ])

      assert_response :bad_request, bad.inspect
    end
    assert_equal 0, TurnRecord.count
  end

  test "a batch must be a list of records within the cap" do
    [ nil, {}, [], [ "turn-1" ] ].each do |records|
      upload(records)

      assert_response :bad_request, records.inspect
    end
    upload(Array.new(TurnRecordBatch::LIMIT + 1) { record("turn-#{it}") })
    assert_response :bad_request
    assert_equal 0, TurnRecord.count
  end

  test "a full batch at the cap is stored" do
    upload(Array.new(TurnRecordBatch::LIMIT) { record("turn-#{it}") })

    assert_response :created
    assert_equal TurnRecordBatch::LIMIT, TurnRecord.count
  end

  test "a record of exactly the byte cap is stored and one byte more is refused" do
    upload([ record_of_bytes("turn-1", TurnRecordBatch::RECORD_BYTES + 1) ])
    assert_response :bad_request

    upload([ record_of_bytes("turn-1", TurnRecordBatch::RECORD_BYTES) ])
    assert_response :created
    assert_equal 1, TurnRecord.count
  end

  test "the record cap counts bytes, not characters" do
    upload([ record("turn-1", user_text: "\u00e9" * 40_000) ])

    assert_response :bad_request
    assert_equal 0, TurnRecord.count
  end

  test "a full batch of records at the byte cap fits under the body cap" do
    upload(Array.new(TurnRecordBatch::LIMIT) { record_of_bytes("turn-#{it}", TurnRecordBatch::RECORD_BYTES) })

    assert_response :created
    assert_equal TurnRecordBatch::LIMIT, TurnRecord.count
  end

  test "a body over the body cap is refused before it is parsed" do
    post "/turn_records", params: "x" * (TurnRecordBatch::BODY_BYTES + 1),
      headers: bearer(@token).merge("Content-Type" => "application/json")

    assert_response :content_too_large
    assert_equal 0, TurnRecord.count
  end

  test "storing records needs a token" do
    post "/turn_records", params: { records: [ record("turn-1") ] }, as: :json

    assert_response :unauthorized
    assert_equal 0, TurnRecord.count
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

  test "records stay out of the request log" do
    log = logged { upload([ record("turn-1", user_text: "sentinel-7c1f") ]) }

    assert_response :created
    assert_match(/Parameters: .*"records" => "\[FILTERED\]"/, log)
    refute_match "sentinel-7c1f", log
  end

  test "a batch sent without the records key stays out of the request log" do
    log = logged do
      post "/turn_records", params: [ record("turn-1", user_text: "sentinel-7c1f") ].to_json,
        headers: bearer(@token).merge("Content-Type" => "application/json")
    end

    assert_response :bad_request
    assert_match(/Parameters: .*"_json" => "\[FILTERED\]"/, log)
    refute_match "sentinel-7c1f", log
  end

  test "the raw VIN stays out of the log, stored or refused" do
    log = logged do
      upload([ record("turn-1") ])
      upload([ record("turn-2", model: "") ])
      upload([ record("turn-3", user_text: "My VIN is #{RAW_VIN}.") ])
      post "/turn_records?vin=#{RAW_VIN}&note=#{RAW_VIN}", params: { vin: RAW_VIN, note: "VIN #{RAW_VIN}", records: [ record("turn-4") ] },
        headers: bearer(@token), as: :json
      post "/turn_records", params: %({"records": [{"vin": "#{RAW_VIN}"}),
        headers: bearer(@token).merge("Content-Type" => "application/json", "Accept" => "application/json")
      assert_response :bad_request
    end

    assert_equal 2, TurnRecord.count
    refute_includes log, RAW_VIN
  end
end
