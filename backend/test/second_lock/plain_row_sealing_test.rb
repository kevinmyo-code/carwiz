require "test_helper"

class PlainRowSealingTest < ActiveSupport::TestCase
  include CapturedLog
  include SealSwitch

  self.use_transactional_tests = false

  EMAIL = "sam@example.com".freeze
  TURNS = [ { "who" => "user", "at_ms" => 1, "text" => "It hisses.", "photo" => false } ].freeze
  LONG_AGO = Time.utc(2026, 12, 1, 9)
  LOOKS_ALMOST_SEALED = %({"p":"x","h":{}}).freeze
  STORED_PLAIN = [ EMAIL, "Sam Lee", "cuts out", "The coil", "It hisses" ].freeze

  setup do
    @install = Install.register.first
    with_seal(false) do
      @call = CallTranscript.find(OlderServer.keeps_transcript(@install, turns: TURNS * 3, log: [ { at_ms: 0, line: "call start" } ], at: LONG_AGO))
      @report = report("The voice cuts out.")
      @look = @install.consults.create!(why: "user_asked", day: LONG_AGO.to_date, answer: "The coil.", updated_at: LONG_AGO)
      @user = User.create!(provider: "google", subject: "sam", name: "Sam Lee", updated_at: LONG_AGO)
      OlderServer.takes_tester_request(email: EMAIL, asked_at: LONG_AGO)
    end
  end

  teardown { [ Install, User, TesterRequest ].each(&:delete_all) }

  def report(said, sealed: false)
    with_seal(sealed) do
      @install.feedbacks.create!(kind: "suggestion", summary: LOOKS_ALMOST_SEALED, user_said: said, app_version: "1", platform: "ios", created_at: LONG_AGO, updated_at: LONG_AGO)
    end
  end

  def seal_all(on: true) = capture_log { with_seal(on) { PlainRowSealing.seal_all } }

  def counts(log) = log.scan(/seal_plain_rows table=(\w+) sealed=(\d+) failed=(\d+)/).to_h { |table, *numbers| [ table, numbers.map(&:to_i) ] }

  def rows = PlainRowSealing::MODELS.call.to_h { |model| [ model, model.order(:id).map(&:attributes) ] }

  def everything_stored = PlainRowSealing::MODELS.call.map { |model| OlderServer.run("SELECT json_agg(kept)::text FROM #{model.table_name} kept") }.join

  def places_on_disk_with(text)
    OlderServer.run("CHECKPOINT")
    OlderServer.run(<<~SQL, text:)
      SELECT string_agg(relname, ' ' ORDER BY relname) FROM pg_class
      WHERE relnamespace IN ('public'::regnamespace, 'pg_toast'::regnamespace) AND relkind IN ('r', 't', 'i')
        AND position(convert_to(:text, 'UTF8') IN pg_read_binary_file(pg_relation_filepath(oid))) > 0
    SQL
  end

  def beside_an_older_transaction
    opened, finished = Queue.new, Queue.new
    older = Thread.new do
      ApplicationRecord.transaction(isolation: :repeatable_read) { opened.push(OlderServer.run("SELECT 1")) && finished.pop }
    end
    opened.pop
    yield
  ensure
    finished.push(true)
    older.join
  end

  def query_planner_samples
    OlderServer.run("SELECT string_agg(concat(most_common_vals, histogram_bounds), ' ') FROM pg_stats WHERE schemaname = 'public'")
  end

  test "with the switch off, nothing changes" do
    stored = everything_stored

    log = seal_all(on: false)

    assert_equal stored, everything_stored
    assert_includes log, "seal_plain_rows skipped why=switched_off"
  end

  test "each plain row is sealed, reads as before, and keeps every other value and time" do
    before = rows

    log = seal_all

    assert_equal PlainRowSealing::MODELS.call.to_h { [ it.table_name, [ 1, 0 ] ] }, counts(log)
    [ "hisses", "call start", "cuts out", "coil", "Sam Lee", EMAIL ].each { |text| [ everything_stored, log ].each { refute_includes it, text } }
    added = { CallTranscript => { "turn_count" => 3, "log_lines" => 1, "tool_answer_count" => 0 }, TesterRequest => { "email_digest" => TesterRequest.digest(EMAIL) } }
    assert_equal before.to_h { |model, kept| [ model, kept.map { it.merge(added.fetch(model, {})) } ] }, rows
  end

  test "the plain text is gone from the disk too, and from the samples that Postgres keeps to plan its queries" do
    OlderServer.takes_tester_request(name: "Kim Lee", email: "kim@example.com", asked_at: LONG_AGO)
    OlderServer.run("ANALYZE tester_requests")
    STORED_PLAIN.each { assert places_on_disk_with(it), it }
    assert_includes query_planner_samples, EMAIL

    seal_all

    STORED_PLAIN.each { assert_nil places_on_disk_with(it), it }
    refute_includes query_planner_samples, EMAIL
  end

  test "a transaction that was open before the run does not keep the plain text on the disk" do
    beside_an_older_transaction { seal_all }

    STORED_PLAIN.each { assert_nil places_on_disk_with(it), it }
  end

  test "a second run finds nothing to do" do
    seal_all
    stored = everything_stored

    log = seal_all

    assert_equal PlainRowSealing::MODELS.call.to_h { [ it.table_name, [ 0, 0 ] ] }, counts(log)
    assert_equal stored, everything_stored
  end

  test "a row with one sealed and one plain column gets the plain one sealed" do
    sealed = report("Sealed already.", sealed: true)
    store(sealed, :summary, "Still plain.")
    kept = stored(sealed, :user_said)

    seal_all

    assert_equal [ "Still plain.", "Sealed already." ], Feedback.find(sealed.id).values_at(:summary, :user_said)
    refute_equal "Still plain.", stored(sealed, :summary)
    assert_equal kept, stored(sealed, :user_said)
  end

  test "nulls stay null, and are not work to do" do
    @user.update_columns(name: nil)
    @look.update_columns(answer: nil)

    log = seal_all

    assert_equal [ nil, nil ], [ stored(@user, :name), stored(@look, :answer) ]
    assert_equal [ [ 0, 0 ], [ 0, 0 ] ], counts(log).values_at("users", "consults")
  end

  test "a row that fails is logged without its text, and the others are sealed" do
    broken = report("Broken words.")
    store(broken, :summary, stored(report("x", sealed: true), :summary).sub(/"at":"../, '"at":"AA'))
    after = report("Later words.")

    log = seal_all

    assert_includes log, "seal_plain_rows failed table=feedbacks id=#{broken.id} error=ActiveRecord::Encryption::Errors::Decryption"
    refute_match(/Broken words|Later words|cuts out/, log)
    assert_equal [ 2, 1 ], counts(log).fetch("feedbacks")
    refute_equal "Later words.", stored(after, :user_said)
    assert_equal "Broken words.", stored(broken, :user_said)
  end

  test "more rows than one batch are all sealed" do
    (PlainRowSealing::BATCH + 5).times { report("Row #{it}") }

    assert_equal [ PlainRowSealing::BATCH + 6, 0 ], counts(seal_all).fetch("feedbacks")
  end

  test "the daily expiry runs it" do
    capture_log { with_seal(true) { DailyExpiry.run_once } }

    refute_includes everything_stored, "Sam Lee"
  end
end
