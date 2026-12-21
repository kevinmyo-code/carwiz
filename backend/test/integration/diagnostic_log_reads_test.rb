require "test_helper"

class DiagnosticLogReadsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze
  LINES = [ { "at" => "2026-12-01T09:00:00Z", "topic" => "ble", "line" => "connect" }, { "at" => "2026-12-01T09:00:02Z", "topic" => "elm", "line" => "ATZ" } ].freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    @phone = Install.register.first
    @robot = Install.register(device: :test_lab).first
    @old = stored(@phone, "batch-old", Time.utc(2026, 12, 1, 9))
    @new = stored(@robot, "batch-new", Time.utc(2026, 12, 13, 9))
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def stored(install, batch_id, at, crashed: false)
    install.diagnostic_logs.create!(batch_id:, app_version: "0.6.0", platform: "android", dropped: 4, lines: LINES, lines_withheld: 1, crashed:,
      first_at: at - 60, last_at: at, uploaded_at: at)
  end

  def admin(key = KEY) = { "X-Otto-Admin-Key" => key }.compact

  def list(since: "2026-11-01T00:00:00Z", key: KEY, **params)
    get "/diagnostic_logs", params: { since:, **params }.compact, headers: admin(key)
  end

  test "the admin key lists batches since a time, oldest first, with their install's device and without their lines" do
    list

    assert_response :ok
    rows = response.parsed_body.fetch("diagnostic_logs")
    assert_equal [ @old.id, @new.id ], rows.map { it["id"] }
    assert_equal({ "install_id" => @robot.id, "device" => "test_lab", "app_version" => "0.6.0", "platform" => "android", "dropped" => 4,
      "lines_withheld" => 1, "line_count" => 2, "first_at" => "2026-12-13T08:59:00.000Z", "last_at" => "2026-12-13T09:00:00.000Z" },
      rows.last.slice("install_id", "device", "app_version", "platform", "dropped", "lines_withheld", "line_count", "first_at", "last_at"))
    refute rows.last.key?("lines")
    assert_nil response.parsed_body.fetch("next")
  end

  test "crashed=true lists only batches that hold a crash" do
    crash = stored(@phone, "batch-crash", Time.utc(2026, 12, 10, 9), crashed: true)
    list(crashed: "true")

    assert_response :ok
    rows = response.parsed_body.fetch("diagnostic_logs")
    assert_equal [ [ crash.id, true ] ], rows.map { [ it["id"], it["crashed"] ] }
  end

  test "install_id lists only that install's batches" do
    list(install_id: @phone.id)

    assert_equal [ @old.id ], response.parsed_body.fetch("diagnostic_logs").map { it["id"] }
  end

  test "since leaves out older batches, and a full page names where the next starts" do
    list(since: "2026-12-10T00:00:00Z")
    assert_equal [ @new.id ], response.parsed_body.fetch("diagnostic_logs").map { it["id"] }

    at = Time.utc(2026, 12, 2, 9)
    DiagnosticLog.insert_all(Array.new(DiagnosticLogReadsController::PAGE) do |n|
      { install_id: @phone.id, batch_id: "page-#{n.to_s.rjust(4, "0")}", app_version: "0.6.0", platform: "android", dropped: 0,
        lines: [], lines_withheld: 0, first_at: at, last_at: at, uploaded_at: at }
    end)
    list
    first = response.parsed_body
    list(since: first.dig("next", "since"), after_id: first.dig("next", "after_id"))
    ids = (first.fetch("diagnostic_logs") + response.parsed_body.fetch("diagnostic_logs")).map { it["id"] }

    assert_equal DiagnosticLog.order(:uploaded_at, :id).pluck(:id), ids
  end

  test "the admin key shows one batch with its lines" do
    get "/diagnostic_logs/#{@new.id}", headers: admin

    assert_response :ok
    assert_equal [ LINES, 1, 4, "test_lab", "batch-new" ], response.parsed_body.values_at("lines", "lines_withheld", "dropped", "device", "batch_id")
  end

  test "a batch that is not there is not found" do
    [ (@new.id + 100).to_s, "x" ].each do |id|
      get "/diagnostic_logs/#{id}", headers: admin
      assert_response :not_found, id
    end
  end

  test "no key, a wrong key, an install token, or an unset server key is not found" do
    [ nil, "wrong", KEY.chop ].each do |key|
      list(key:)
      assert_response :not_found, key.inspect
      get "/diagnostic_logs/#{@new.id}", headers: admin(key)
      assert_response :not_found, key.inspect
    end
    get "/diagnostic_logs", params: { since: "2026-11-01T00:00:00Z" }, headers: bearer(register)
    assert_response :not_found
    Rails.configuration.x.feedback_read_key = nil
    list
    assert_response :not_found
  end

  test "a since that is not a time or an after_id that is not a whole number is refused" do
    list(since: "yesterday")
    assert_response :bad_request
    list(after_id: "1.5")
    assert_response :bad_request
  end
end
