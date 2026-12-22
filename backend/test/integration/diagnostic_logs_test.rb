require "test_helper"

class DiagnosticLogsTest < ActionDispatch::IntegrationTest
  include DeletionRace
  include CapturedLog
  include Incompressible

  RAW_VIN = "1HGCM82633A004352"
  LINES = [
    { at: "2026-12-14T09:00:00.120Z", topic: "ble", line: "connect OBDII rssi=-61" },
    { at: "2026-12-14T09:00:01Z", topic: "elm", line: "ATZ -> ELM327 v1.5" },
    { at: "2026-12-14T11:00:05+02:00", topic: "scan", line: "mode 03 codes=1" }
  ].freeze

  setup do
    travel_to Time.utc(2026, 12, 14, 12)
    @token = register
  end

  def batch(batch_id = "batch-0001", **fields)
    { batch_id:, app_version: "0.6.0", platform: "android", dropped: 0, lines: LINES }.merge(fields)
  end

  def upload(body = batch, token: @token)
    post "/diagnostic_logs", params: body, headers: bearer(token), as: :json
  end

  def line(text = "turn end", topic: "live") = { at: "2026-12-14T09:00:00Z", topic:, line: text }

  test "a batch is stored with its lines, its drop count, and the span of its times" do
    upload(batch(dropped: 12))

    assert_response :created
    stored = DiagnosticLog.sole
    assert_equal [ "batch-0001", "0.6.0", "android", 12, 0 ], stored.attributes.values_at("batch_id", "app_version", "platform", "dropped", "lines_withheld")
    assert_equal LINES.map(&:stringify_keys), stored.lines
    assert_equal [ Time.utc(2026, 12, 14, 9, 0, 0.12r), Time.utc(2026, 12, 14, 9, 0, 5) ], [ stored.first_at, stored.last_at ]
    assert_in_delta Time.current, stored.uploaded_at, 5
  end

  test "each topic is stored" do
    upload(batch(lines: DiagnosticLogForm::TOPICS.map { line(topic: it) }))

    assert_response :created
    assert_equal DiagnosticLogForm::TOPICS, DiagnosticLog.sole.lines.map { it["topic"] }
  end

  test "a batch with a crash line is marked crashed, and one without is not" do
    upload(batch("batch-crash", lines: [ line("ble lost"), line("IllegalStateException: gatt closed", topic: "crash") ]))
    upload(batch("batch-plain"))

    assert_equal({ "batch-crash" => true, "batch-plain" => false }, DiagnosticLog.pluck(:batch_id, :crashed).to_h)
  end

  test "a full batch of the longest lines is stored" do
    upload(batch(lines: Array.new(DiagnosticLogForm::LINES.max) { line("a" * DiagnosticLogForm::LINE_CHARS) }))

    assert_response :created
    assert_equal DiagnosticLogForm::LINES.max, DiagnosticLog.sole.lines.size
  end

  test "a line that holds a VIN is withheld and counted, and the rest are stored" do
    upload(batch(lines: [ line("vin read #{RAW_VIN}", topic: "elm"), line("0902 -> 1HG CM8 2633 A004352", topic: "elm"), line("rpm 820") ]))

    assert_response :created
    stored = DiagnosticLog.sole
    assert_equal [ [ "rpm 820" ], 2 ], [ stored.lines.map { it["line"] }, stored.lines_withheld ]
    refute_includes stored.attributes.to_json, RAW_VIN
  end

  test "a batch whose every line holds a VIN is stored with no lines and its times" do
    upload(batch(lines: [ line("vin #{RAW_VIN}") ]))

    assert_response :created
    assert_equal [ [], 1, Time.utc(2026, 12, 14, 9) ], DiagnosticLog.sole.attributes.values_at("lines", "lines_withheld", "first_at")
  end

  test "a VIN in the app version refuses the batch" do
    upload(batch(app_version: RAW_VIN))

    assert_response :bad_request
    assert_equal 0, DiagnosticLog.count
  end

  test "a missing, unknown, or wrong field refuses the batch" do
    [
      batch.except(:lines),
      batch.except(:dropped),
      batch(vin: RAW_VIN),
      batch("short"),
      batch("x" * 65),
      batch("has space1"),
      batch("has/slash"),
      batch(7),
      batch(app_version: ""),
      batch(platform: "web"),
      batch(dropped: -1),
      batch(dropped: 1.5),
      batch(dropped: "3"),
      batch(lines: []),
      batch(lines: {}),
      batch(lines: Array.new(DiagnosticLogForm::LINES.max + 1) { line }),
      batch(lines: [ line.merge(topic: "voice") ]),
      batch(lines: [ line.except(:topic) ]),
      batch(lines: [ line.merge(level: "D") ]),
      batch(lines: [ line.merge(line: 7) ]),
      batch(lines: [ line.merge(line: "a\u0000b") ]),
      batch(lines: [ line("a" * (DiagnosticLogForm::LINE_CHARS + 1)) ]),
      batch(lines: [ line.merge(at: "2026-12-14T09:00:00") ]),
      batch(lines: [ line.merge(at: "yesterday") ]),
      batch(lines: [ line.merge(at: "2026-12-14T09:00:00.1234567891Z") ]),
      batch(lines: [ line.merge(at: 1_765_700_000_000) ]),
      batch(lines: [ line.merge(at: "300000-01-01T00:00:00Z") ]),
      batch(lines: [ line.merge(at: "1969-12-31T23:59:59Z") ])
    ].each_with_index do |bad, n|
      upload(bad)

      assert_response :bad_request, n.to_s
    end
    assert_equal 0, DiagnosticLog.count
  end

  test "a body sent as a list is refused" do
    post "/diagnostic_logs", params: [ line ].to_json, headers: bearer(@token).merge("Content-Type" => "application/json")

    assert_response :bad_request
  end

  test "a line stamped by a phone whose clock reset to 1970 is stored" do
    upload(batch(lines: [ line.merge(at: "1970-01-01T00:00:12Z") ]))

    assert_response :created
    assert_equal Time.utc(1970, 1, 1, 0, 0, 12), DiagnosticLog.sole.first_at
  end

  test "the same batch sent twice is stored once, keeps the first copy, and the repeat answers ok" do
    upload

    upload(batch(dropped: 9))

    assert_response :ok
    assert_equal [ 0 ], DiagnosticLog.pluck(:dropped)
  end

  test "each install keeps its own batch ids" do
    upload

    upload(token: register)

    assert_response :created
    assert_equal 2, DiagnosticLog.count
  end

  test "a Google Play test device's batch is stored" do
    post "/installs", params: { device: "test_lab" }, as: :json
    upload(token: response.parsed_body.fetch("token"))

    assert_response :created
    assert DiagnosticLog.sole.install.test_lab?
  end

  test "uploading needs a valid token" do
    post "/diagnostic_logs", params: batch, as: :json
    assert_response :unauthorized
    upload(token: "not-a-real-token")
    assert_response :unauthorized
    assert_equal 0, DiagnosticLog.count
  end

  test "an install may upload 60 batches a day, the 61st is refused until the next UTC day, and a repeat still answers ok" do
    60.times { upload(batch("batch-#{it.to_s.rjust(4, "0")}")) }
    assert_response :created

    upload(batch("batch-0060"))

    assert_response :too_many_requests
    assert_equal({ "diagnostic_logs_today" => 60, "daily_diagnostic_log_limit" => 60 }, response.parsed_body)
    assert_equal 60, DiagnosticLog.count
    upload(batch("batch-0000"))
    assert_response :ok

    travel_to Time.utc(2026, 12, 15, 0, 1)
    upload(batch("batch-0060"))
    assert_response :created
  end

  test "once all installs together store 20,000 batches in a UTC day, a new one is refused with 429, and a repeat still answers ok" do
    upload(batch("kept-batch"))
    others = Array.new(40) { Install.register.first }
    now = Time.current
    DiagnosticLog.insert_all(Array.new(DiagnosticLog::ALL_INSTALLS_DAILY_LIMIT - 1) do |n|
      { install_id: others[n % 40].id, batch_id: "other-#{n.to_s.rjust(5, "0")}", app_version: "0.6.0", platform: "android", dropped: 0,
        lines: [], lines_withheld: 0, first_at: now, last_at: now, uploaded_at: now }
    end)

    upload(batch("one-too-many"))

    assert_response :too_many_requests
    assert_equal({ "why" => "all_installs_limit", "all_installs_daily_diagnostic_log_limit" => 20_000, "all_installs_daily_diagnostic_log_bytes" => 50.megabytes }, response.parsed_body)
    assert_equal DiagnosticLog::ALL_INSTALLS_DAILY_LIMIT, DiagnosticLog.count
    upload(batch("kept-batch"))
    assert_response :ok

    travel_to Time.utc(2026, 12, 15, 0, 1)
    upload(batch("one-too-many"))
    assert_response :created
  end

  test "once all installs together fill a UTC day's bytes, as Postgres keeps them, a new batch is refused and a repeat still answers ok" do
    stub_const(DiagnosticLog, :ALL_INSTALLS_DAILY_BYTES, 60.kilobytes) do
      upload(batch("repeats-itself", lines: Array.new(1_500) { line("a" * 300) }))
      upload(batch("fills-the-day", lines: Array.new(100) { line(incompressible(300)) }), token: register)
      assert_response :created

      upload(batch("one-too-many"))

      assert_response :too_many_requests
      upload(batch("repeats-itself"))
      assert_response :ok

      travel_to Time.utc(2026, 12, 15, 0, 1)
      upload(batch("one-too-many"))
      assert_response :created
    end
  end

  test "deleting the logs removes only this install's and answers no content each time" do
    upload
    upload(batch("batch-0002"))
    other = register
    upload(token: other)

    2.times do
      delete "/diagnostic_logs", headers: bearer(@token)
      assert_response :no_content
    end

    assert_equal [ Install.authenticate(other).id ], DiagnosticLog.pluck(:install_id)
    get "/install", headers: bearer(@token)
    assert_response :ok
  end

  test "deleting needs a valid token and deletes nothing without one" do
    upload

    delete "/diagnostic_logs"
    assert_response :unauthorized
    delete "/diagnostic_logs", headers: bearer("not-a-real-token")
    assert_response :unauthorized

    assert_equal 1, DiagnosticLog.count
  end

  test "Delete my data deletes the install's logs" do
    upload

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal 0, DiagnosticLog.count
  end

  test "an upload whose install is deleted before it writes gets unauthorized and leaves no row" do
    deleted_after_authentication { upload }

    assert_response :unauthorized
    assert_equal 0, DiagnosticLog.count
  end

  test "log lines and a raw VIN stay out of the request log" do
    log = capture_log do
      upload(batch(lines: [ line("sentinel-4b8e"), line("vin #{RAW_VIN}") ]))
      upload(batch("batch-0002", app_version: RAW_VIN))
    end

    assert_match "diagnostic_log stored", log
    refute_match "sentinel-4b8e", log
    refute_includes log, RAW_VIN
  end

  test "a body over the body cap is refused before it is parsed" do
    post "/diagnostic_logs", params: "x" * (RequestBodyLimit::BODY_BYTES + 1), headers: bearer(@token).merge("Content-Type" => "application/json")

    assert_response :content_too_large
    assert_equal 0, DiagnosticLog.count
  end
end
