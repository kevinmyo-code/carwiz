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
      vin_sha256: Digest::SHA256.hexdigest(RAW_VIN)
    }.merge(fields)
  end

  def record_of_bytes(turn_id, bytes)
    padding = bytes - JSON.generate(record(turn_id, user_text: "")).bytesize
    record(turn_id, user_text: "a" * padding)
  end

  def upload(records, token: @token)
    post "/turn_records", params: { records: }, headers: bearer(token), as: :json
  end

  test "a batch is stored with every field" do
    upload([ record("turn-1"), record("turn-2", vin_sha256: nil) ])

    assert_response :created
    assert_equal({ "stored" => 2, "repeated" => 0 }, response.parsed_body)
    sent = record("turn-1").deep_stringify_keys
    assert_equal sent, TurnRecord.find_by!(turn_id: "turn-1").attributes.slice(*sent.keys)
    assert_nil TurnRecord.find_by!(turn_id: "turn-2").vin_sha256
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

  test "a raw VIN is refused" do
    [
      record("turn-1", vin_sha256: RAW_VIN),
      record("turn-1", vin_sha256: Digest::SHA256.hexdigest(RAW_VIN).upcase),
      record("turn-1", vin: RAW_VIN)
    ].each do |bad|
      upload([ bad ])

      assert_response :bad_request
    end
    assert_equal 0, TurnRecord.count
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
end
