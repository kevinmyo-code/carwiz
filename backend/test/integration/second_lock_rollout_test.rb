require "test_helper"

class SecondLockRolloutTest < ServerTestCase
  include ConsultRequests
  include SealSwitch

  KEY = "test-admin-key-0123456789abcdef".freeze
  SENTINEL = /quill/i
  NAME = "Nora Quill".freeze
  EMAIL = "nora.quill@example.com".freeze
  SUMMARY = "The quill noise is back.".freeze
  SAID = "I hear a quill noise again.".freeze
  LOOK = "It is most likely the quill bearing.".freeze
  TURNS = [ { "who" => "user", "at_ms" => 1_200, "text" => "A quill noise.", "photo" => false } ].freeze
  LOG = [ { "at_ms" => 0, "line" => "heard quill" }, { "at_ms" => 5, "line" => "call end" } ].freeze
  TOOL_ANSWERS = [ { "at_ms" => 900, "tool" => "read_codes", "answer" => "quill code" } ].freeze
  SEALED = {
    User => %i[name], CallTranscript => %i[turns log tool_answers], Feedback => %i[summary user_said], Consult => %i[answer], TesterRequest => %i[name email]
  }.freeze
  SETTINGS = %i[feedback_read_key github_api_url feedback_issues].freeze

  setup do
    @kept = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    @github = FakeVendor.new
    Rails.configuration.x.feedback_read_key = KEY
    Rails.configuration.x.github_api_url = @github.url
    Rails.configuration.x.feedback_issues = nil
    @token = register
    Install.authenticate(@token).update!(user: User.create!(provider: "google", subject: "nora"))
  end

  teardown do
    @kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) }
    @github.close
  end

  def by_phone(request_class, path, body = nil)
    send_request(request_class, path, { "Authorization" => "Bearer #{@token}", "Content-Type" => "application/json" }, body&.to_json)
  end

  def by_admin(path) = send_request(Net::HTTP::Get, path, { "X-Otto-Admin-Key" => KEY })

  def ask_to_test(**changed)
    send_request(Net::HTTP::Post, "/tester_requests", { "Content-Type" => "text/plain" },
      { name: NAME, email: EMAIL, phone: "Android", make: "Honda", year: "2009", reason: "", company: "", **changed }.to_json)
  end

  def everything_is_written
    opus_answers(LOOK)
    [
      by_phone(Net::HTTP::Patch, "/profile", { name: NAME }),
      by_phone(Net::HTTP::Post, "/call_transcripts", { call_id: "1", started_at: Time.current.iso8601, length_ms: 60_000, app_version: "1", platform: "ios", tools: [], turns: TURNS, log: LOG, tool_answers: TOOL_ANSWERS }),
      by_phone(Net::HTTP::Post, "/feedback", { type: "suggestion", summary: SUMMARY, user_said: SAID, app_version: "1", platform: "ios" }),
      consult(@token),
      ask_to_test
    ].each { assert_includes 200..201, it.code.to_i, it.body }
  end

  def an_older_server_wrote_everything
    install = Install.authenticate(@token)
    findings_hmac = ConsultAsk.new(why: nil, question: nil, car: "Civic", codes: %w[P0301 P0171], facts: nil).findings_hmac(Rails.configuration.x.vin_hash_key)
    OlderServer.run("UPDATE users SET name = :name", name: NAME)
    OlderServer.keeps_transcript(install, turns: TURNS, log: LOG, tool_answers: TOOL_ANSWERS)
    OlderServer.run("INSERT INTO feedbacks (install_id, kind, summary, user_said, app_version, platform, created_at, updated_at) VALUES (:id, 'suggestion', :summary, :said, '1', 'ios', now(), now())", id: install.id, summary: SUMMARY, said: SAID)
    OlderServer.run("INSERT INTO consults (install_id, findings_hmac, why, day, answer, created_at, updated_at) VALUES (:id, :findings_hmac, 'user_asked', :day, :answer, now(), now())", id: install.id, findings_hmac:, day: Date.current, answer: LOOK)
    OlderServer.takes_tester_request(name: NAME, email: EMAIL)
  end

  def reads
    {
      profile: -> { by_phone(Net::HTTP::Get, "/profile") },
      transcripts: -> { by_admin("/call_transcripts?since=2026-01-01T00:00:00Z") },
      transcript: -> { by_admin("/call_transcripts/#{CallTranscript.pick(:id)}") },
      feedback: -> { by_admin("/feedback?since=2026-01-01T00:00:00Z") },
      deeper_look: -> { consult(@token) },
      tester_requests: -> { by_admin("/admin/tester_requests") }
    }
  end

  def filed_issue
    Rails.configuration.x.feedback_issues = FeedbackIssuesTarget::Target.new(token: "test-issues-token", repo: "owner/reports")
    @github.reply(201, { number: 7 }.to_json)
    FeedbackFiling.file_unfiled
    JSON.parse(@github.requests.pop(true).body)
  ensure
    Feedback.update_all(github_issue: nil)
  end

  def assert_everything_reads
    answers = reads.transform_values { |read| read.call.tap { |answer| assert_equal "200", answer.code, answer.body }.then { json(it) } }
    assert_equal NAME, answers.dig(:profile, "name")
    assert_equal [ 1, 2, 1 ], answers.dig(:transcripts, "transcripts").sole.values_at("turn_count", "log_lines", "tool_answer_count")
    assert_equal [ TURNS, LOG, TOOL_ANSWERS ], answers[:transcript].values_at("turns", "log", "tool_answers")
    assert_equal [ SUMMARY, SAID ], answers.dig(:feedback, "feedback").sole.values_at("summary", "user_said")
    assert_equal [ LOOK, true ], answers[:deeper_look].values_at("answer", "reused")
    assert_equal [ NAME, EMAIL ], answers.dig(:tester_requests, "tester_requests").sole.values_at("name", "email")
    issue = filed_issue
    assert_equal "[suggestion] #{SUMMARY}", issue["title"]
    assert_includes issue["body"], SAID
  end

  def whole_rows = SEALED.keys.to_h { |model| [ model, OlderServer.run("SELECT json_agg(kept)::text FROM #{model.table_name} kept") ] }

  test "what an older server wrote is read with the switch off and on" do
    an_older_server_wrote_everything

    [ false, true ].each { |on| with_seal(on) { assert_everything_reads } }
    whole_rows.each { |model, rows| assert_match SENTINEL, rows, model.name }
  end

  test "what was sealed with the switch on is read with it on, and with it off after a rollback" do
    with_seal(true) { everything_is_written }

    [ true, false ].each { |on| with_seal(on) { assert_everything_reads } }
  end

  test "with the switch off, everything is stored as plain text" do
    with_seal(false) { everything_is_written }

    SEALED.each { |model, columns| columns.each { |column| assert_match SENTINEL, stored(model.sole, column).to_s, "#{model}.#{column}" } }
  end

  test "with the switch on, no stored row and no log line holds the text" do
    log = capture_log do
      with_seal(true) do
        everything_is_written
        assert_everything_reads
        ask_to_test(make: "Mazda")
      end
    end

    whole_rows.each { |model, rows| refute_match SENTINEL, rows, model.name }
    refute_match SENTINEL, log
    refute_match SENTINEL, @puma_log.string
    assert_match(/INSERT INTO "feedbacks"/, log)
  end

  test "with another SECRET_KEY_BASE every read of sealed text fails, and none answers with it" do
    with_seal(true) { everything_is_written }
    ciphertexts = SEALED.flat_map { |model, columns| columns.map { |column| JSON.parse(stored(model.sole, column)).fetch("p") } }

    with_secret_key_base("another-secret-" * 5) do
      reads.except(:transcripts).each do |name, read|
        answer = read.call

        assert_equal "500", answer.code, name
        ciphertexts.each { |ciphertext| refute_includes answer.body, ciphertext, name }
      end
      assert_raises(ActiveRecord::Encryption::Errors::Decryption) { filed_issue }
      assert_empty @github.requests
      assert_equal "200", reads.fetch(:transcripts).call.code
    end
  end

  test "a user without a name and a deeper look without an answer stay null" do
    with_seal(true) do
      consult = Install.authenticate(@token).consults.create!(why: "user_asked", day: Date.current)

      assert_equal [ nil, nil ], [ stored(User.sole, :name), stored(consult, :answer) ]
      assert_nil json(by_phone(Net::HTTP::Get, "/profile")).fetch("name")
      assert_equal 0, Consult.answered.count
    end
  end
end
