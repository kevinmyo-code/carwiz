require "test_helper"

class SyncRaceTest < ServerTestCase
  include SyncRequests

  self.use_transactional_tests = false
  self.lock_threads = false

  setup do
    @phone, @tablet = 2.times.map { signed_in("mine") }
    @user = user_of(@phone)
  end

  teardown do
    Install.delete_all
    User.delete_all
  end

  def ask(request_class, path, token, body = nil)
    response = send_request(request_class, path, bearer(token).merge("Content-Type" => "application/json"), body&.to_json)
    [ response.code.to_i, response.body.presence && JSON.parse(response.body) ]
  end

  def bearer(token) = { "Authorization" => "Bearer #{token}" }

  def give_key = ask(Net::HTTP::Post, "/sync/key", @phone).last.fetch("key_id")

  def push_at_zero(token, name, key_id) = ask(Net::HTTP::Post, "/sync/garage", token, { key_id:, after: 0, records: [ record(name), record("shared", name) ] })

  def waiting = ApplicationRecord.uncached { ApplicationRecord.connection.select_value("SELECT COUNT(*) FROM pg_locks WHERE NOT granted") }

  def queued_behind_the_user(*requests)
    answers = User.transaction do
      @user.lock!
      requests.each.with_index(1).map do |request, place|
        Thread.new(&request).tap { assert eventually { waiting == place }, "request #{place} did not wait for the user's lock" }
      end
    end
    answers.map(&:value)
  end

  def assert_nothing_stored_when_the_phone_leaves(&leave)
    key_id = give_key

    answer = User.transaction do
      @user.lock!
      Thread.new { push_at_zero(@phone, "phone", key_id) }.tap do
        assert eventually { waiting == 1 }
        Thread.new(&leave).join
      end
    end.value

    assert_equal [ 403, { "error" => "not_signed_in" } ], answer
    assert_equal 0, SyncedRecord.count
  end

  test "two pushes at the same moment store exactly one, and the other is behind" do
    key_id = give_key

    answers = queued_behind_the_user(-> { push_at_zero(@phone, "phone", key_id) }, -> { push_at_zero(@tablet, "tablet", key_id) })

    assert_equal [ [ 200, { "head" => 2 } ], [ 409, { "error" => "behind", "head" => 2 } ] ], answers
    assert_equal [ [ 1, record_id("phone") ], [ 2, record_id("shared") ] ], SyncedRecord.order(:number).pluck(:number, :record_id)
  end

  test "two first asks at the same moment get one key" do
    answers = queued_behind_the_user(*[ @phone, @tablet ].map { |token| -> { ask(Net::HTTP::Post, "/sync/key", token) } })

    assert_equal [ 200, 200 ], answers.map(&:first)
    assert_equal 1, answers.map(&:last).uniq.size
    assert_equal 1, SyncKey.count
  end

  test "a push that waits for an account deletion is unauthorized and stores nothing" do
    key_id = give_key

    answers = queued_behind_the_user(-> { ask(Net::HTTP::Delete, "/account", @tablet) }, -> { push_at_zero(@phone, "phone", key_id) })

    assert_equal [ [ 204, nil ], [ 401, nil ] ], answers
    assert_equal [ 0, 0, 0 ], [ User, SyncKey, SyncedRecord ].map(&:count)
  end

  test "an account deletion that waits for a push deletes what it stored" do
    key_id = give_key

    answers = queued_behind_the_user(-> { push_at_zero(@phone, "phone", key_id) }, -> { ask(Net::HTTP::Delete, "/account", @tablet) })

    assert_equal [ 200, 204 ], answers.map(&:first)
    assert_equal [ 0, 0, 0 ], [ User, SyncKey, SyncedRecord ].map(&:count)
  end

  test "a push whose install signs out while it waits stores nothing" do
    assert_nothing_stored_when_the_phone_leaves { Install.authenticate(@phone).sign_out }
  end

  test "a push whose install signs in to another account while it waits stores nothing" do
    assert_nothing_stored_when_the_phone_leaves { link(@phone, "theirs") }
  end

  test "phones that push and pull at once end with the account's records" do
    key_id = give_key
    settled = [ @phone, @tablet ].map do |token|
      Thread.new do
        head = 0
        seen = {}
        pull_all = lambda do
          loop do
            _, page = ask(Net::HTTP::Get, "/sync/garage?key_id=#{key_id}&after=#{head}", token)
            page["records"].each { |entry| seen[entry["id"]] = entry["sealed"] }
            head = page["head"]
            break unless page["more"]
          end
        end
        25.times do |turn|
          status, = ask(Net::HTTP::Post, "/sync/garage", token, { key_id:, after: head, records: [ record("shared-#{turn % 5}", "#{token.first(5)}-#{turn}") ] })
          assert_includes [ 200, 409 ], status
          pull_all.call
        end
        -> { pull_all.call.then { seen } }
      end
    end.map(&:value)

    stored = SyncedRecord.order(:number).to_h { [ it.record_id, [ it.sealed ].pack("m0") ] }
    settled.each { assert_equal stored, it.call }
  end
end
