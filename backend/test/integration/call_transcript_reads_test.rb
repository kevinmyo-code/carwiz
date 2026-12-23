require "test_helper"

class CallTranscriptReadsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze
  TURNS = [ { "who" => "user", "at_ms" => 1_200, "text" => "Any codes?", "photo" => false } ].freeze
  LOG = [ { "at_ms" => 0, "line" => "call start" }, { "at_ms" => 1_250, "line" => "turn end ms=420" } ].freeze
  CAR = { "year" => 2019, "make" => "Volkswagen", "model" => "Golf GTI", "engine_liters" => 2.0, "fuel" => "Gasoline", "codes" => [ "P0420" ] }.freeze
  ANSWERS = [ { "at_ms" => 900, "tool" => "read_freeze_frame", "answer" => "rpm 2100" } ].freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
    install = Install.register.first
    @old = stored(install, "1", Time.utc(2026, 12, 1, 9))
    @new = stored(install, "2", Time.utc(2026, 12, 13, 9))
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def stored(install, call_id, at)
    install.call_transcripts.create!(call_id:, turns: TURNS, turns_withheld: 1, tools: [ "read_codes" ], started_at: at,
      length_ms: 60_000, app_version: "0.4.1", platform: "android", uploaded_at: at, log: LOG, log_withheld: 3,
      car: CAR, tool_answers: ANSWERS, tool_answers_withheld: 1, rating: "bad", rating_why: "misheard")
  end

  def admin(key = KEY) = { "X-Otto-Admin-Key" => key }.compact

  def list(since: "2026-11-01T00:00:00Z", key: KEY, after_id: nil)
    get "/call_transcripts", params: { since:, after_id: }.compact, headers: admin(key)
  end

  test "the admin key lists transcripts since a time, oldest first, without their words or log lines" do
    list

    assert_response :ok
    rows = response.parsed_body.fetch("transcripts")
    assert_equal [ @old.id, @new.id ], rows.map { it["id"] }
    assert_equal({ "call_id" => "2", "length_ms" => 60_000, "tools" => [ "read_codes" ], "turns_withheld" => 1, "turn_count" => 1,
      "log_lines" => 2, "log_withheld" => 3, "app_version" => "0.4.1", "platform" => "android", "car" => CAR,
      "tool_answer_count" => 1, "tool_answers_withheld" => 1, "rating" => "bad", "rating_why" => "misheard" },
      rows.last.slice("call_id", "length_ms", "tools", "turns_withheld", "turn_count", "log_lines", "log_withheld", "app_version", "platform",
        "car", "tool_answer_count", "tool_answers_withheld", "rating", "rating_why"))
    refute rows.last.key?("turns")
    refute rows.last.key?("log")
    refute rows.last.key?("tool_answers")
    assert_nil response.parsed_body.fetch("next")
  end

  test "a transcript keeps its counts, and one from an older server that has none is counted in the list" do
    older = OlderServer.keeps_transcript(Install.first, turns: TURNS * 3, log: LOG, tool_answers: [], at: Time.utc(2026, 12, 14, 9))

    list

    rows = response.parsed_body.fetch("transcripts")
    assert_equal [ [ @new.id, 1, 2, 1 ], [ older, 3, 2, 0 ] ], rows.last(2).map { it.values_at("id", "turn_count", "log_lines", "tool_answer_count") }
    assert_equal [ [ 1, 2, 1 ], [ nil, nil, nil ] ], CallTranscript.where(id: [ @new.id, older ]).order(:id).pluck(:turn_count, :log_lines, :tool_answer_count)
  end

  test "since leaves out older transcripts, and a full page names where the next starts" do
    list(since: "2026-12-10T00:00:00Z")
    assert_equal [ @new.id ], response.parsed_body.fetch("transcripts").map { it["id"] }

    install = Install.first
    at = Time.utc(2026, 12, 2, 9)
    CallTranscript.insert_all(Array.new(CallTranscriptReadsController::PAGE) do |n|
      { install_id: install.id, call_id: "page-#{n}", turns: [], turns_withheld: 0, tools: [], started_at: at, length_ms: 1,
        app_version: "0.4.1", platform: "android", uploaded_at: at, turn_count: 0 }
    end)
    list
    first = response.parsed_body
    list(since: first.dig("next", "since"), after_id: first.dig("next", "after_id"))
    ids = (first.fetch("transcripts") + response.parsed_body.fetch("transcripts")).map { it["id"] }

    assert_equal CallTranscript.order(:uploaded_at, :id).pluck(:id), ids
  end

  test "the admin key shows one transcript with its turns, its log, its car, and its tool answers" do
    get "/call_transcripts/#{@new.id}", headers: admin

    assert_response :ok
    assert_equal TURNS, response.parsed_body.fetch("turns")
    assert_equal [ LOG, 3 ], response.parsed_body.values_at("log", "log_withheld")
    assert_equal [ CAR, ANSWERS, 1 ], response.parsed_body.values_at("car", "tool_answers", "tool_answers_withheld")
    assert_equal "2", response.parsed_body.fetch("call_id")
  end

  test "a transcript that is not there is not found" do
    [ (@new.id + 100).to_s, "x" ].each do |id|
      get "/call_transcripts/#{id}", headers: admin
      assert_response :not_found, id
    end
  end

  test "no key, a wrong key, an install token, or an unset server key is not found" do
    [ nil, "wrong", KEY.chop ].each do |key|
      list(key:)
      assert_response :not_found, key.inspect
      get "/call_transcripts/#{@new.id}", headers: admin(key)
      assert_response :not_found, key.inspect
    end
    get "/call_transcripts", params: { since: "2026-11-01T00:00:00Z" }, headers: bearer(register)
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
