require "test_helper"

class PlainRowSealingTest < ActiveSupport::TestCase
  include CapturedLog
  include SealSwitch

  EMAIL = "sam@example.com".freeze
  TURNS = [ { "who" => "user", "at_ms" => 1, "text" => "It hisses.", "photo" => false } ].freeze
  LONG_AGO = Time.utc(2026, 12, 1, 9)
  LOOKS_ALMOST_SEALED = %({"p":"x","h":{}}).freeze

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

  def report(said, sealed: false)
    with_seal(sealed) do
      @install.feedbacks.create!(kind: "suggestion", summary: LOOKS_ALMOST_SEALED, user_said: said, app_version: "1", platform: "ios", created_at: LONG_AGO, updated_at: LONG_AGO)
    end
  end

  def seal_all(on: true) = capture_log { with_seal(on) { PlainRowSealing.seal_all } }

  def counts(log) = log.scan(/seal_plain_rows table=(\w+) sealed=(\d+) failed=(\d+)/).to_h { |table, *numbers| [ table, numbers.map(&:to_i) ] }

  def rows = PlainRowSealing::MODELS.call.to_h { |model| [ model, model.order(:id).map(&:attributes) ] }

  def everything_stored = PlainRowSealing::MODELS.call.map { |model| OlderServer.run("SELECT json_agg(kept)::text FROM #{model.table_name} kept") }.join

  def keep_tester_request(car_make, at:)
    travel_to(at) { with_seal(true) { TesterRequest.keep({ name: "Sam Lee", email: EMAIL, phone: "iPhone", car_make:, car_year: 2011, reason: nil }) } }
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

  test "of two requests with one email, the newer one stays" do
    plain_at = 2.days.ago
    { "the sealed one" => [ 1.day.ago, "Mazda" ], "the plain one" => [ 3.days.ago, "Honda" ] }.each do |newer, (sealed_at, left)|
      TesterRequest.delete_all
      keep_tester_request("Mazda", at: sealed_at)
      OlderServer.takes_tester_request(email: EMAIL, car_make: "Honda", asked_at: plain_at)

      seal_all

      assert_equal [ [ EMAIL, left ] ], TesterRequest.all.map { [ it.email, it.car_make ] }, newer
      refute_includes everything_stored, EMAIL
    end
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
