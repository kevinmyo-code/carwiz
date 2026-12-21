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
end
