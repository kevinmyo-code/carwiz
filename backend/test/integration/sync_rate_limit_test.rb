require "test_helper"

class SyncRateLimitTest < ActionDispatch::IntegrationTest
  include SyncRequests

  test "an install gets 600 sync requests an hour, all three kinds counted together" do
    phone, tablet = 2.times.map { signed_in("mine") }
    key_id = key_id_of(phone)
    statuses = 599.times.map do |turn|
      turn.even? ? pull(phone, after: 0, key_id:) : push(phone, [], after: 0, key_id:)
      response.status
    end

    assert_equal({ 200 => 300, 400 => 299 }, statuses.tally)
    [ ask_key(phone), pull(phone, after: 0, key_id:), push(phone, [ record("car") ], after: 0, key_id:, store: "memory") ].each do |body|
      assert_equal({ "error" => "too_many_sync_requests" }, body)
    end
    assert_response :too_many_requests
    assert_equal key_id, key_id_of(tablet)
    travel(1.hour + 1.second) { assert_equal key_id, key_id_of(phone) }
  end

  test "one user's phones upload 60,000,000 sealed bytes an hour together, and still pull past that" do
    phone, tablet = 2.times.map { signed_in("mine") }
    key_id = key_id_of(phone)
    scans = 20.times.map { record("scan-#{it}", size: 100_000) }
    30.times do |turn|
      push([ phone, tablet ][turn % 2], scans, after: 20 * turn, key_id:)
      assert_response :ok
    end

    [ phone, tablet ].each { assert_equal({ "error" => "too_many_sync_bytes" }, push(it, [ record("car") ], after: 600, key_id:)) }
    assert_response :too_many_requests
    assert_equal 20, SyncedRecord.count
    assert_equal 600, pull(phone, after: 590, key_id:)["head"]
    push(signed_in("theirs"), [ record("car") ], after: 0)
    assert_response :ok
    travel(1.hour + 1.second) { assert_equal({ "head" => 601 }, push(phone, [ record("car") ], after: 600, key_id:)) }
  end
end
