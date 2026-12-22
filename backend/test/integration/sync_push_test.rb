require "test_helper"

class SyncPushTest < ActionDispatch::IntegrationTest
  include SyncRequests
  include CapturedLog

  setup do
    @phone, @tablet = 2.times.map { signed_in("mine") }
    @stranger = signed_in("theirs")
    @key_id = key_id_of(@phone)
  end

  def everything(token, store: "garage") = pull(token, after: 0, store:)

  def full?(body) = response.status == 413 && body == { "error" => "full" }

  test "one phone's push reaches the user's other phone, in the order sent" do
    sent = [ record("car"), record("entry"), record("scan") ]

    assert_equal({ "head" => 3 }, push(@phone, sent, after: 0))

    assert_response :ok
    assert_equal({ "head" => 3, "more" => false, "records" => as_pulled(*sent) }, everything(@tablet))
  end

  test "a replaced record moves to its new number, and a deleted one stays with no content" do
    push(@phone, [ record("car"), record("entry"), record("scan") ], after: 0)

    assert_equal({ "head" => 5 }, push(@tablet, [ deleted("entry"), record("car", "renamed") ], after: 3))

    assert_equal as_pulled(record("scan"), deleted("entry"), record("car", "renamed")), everything(@phone)["records"]
    assert_equal as_pulled(deleted("entry"), record("car", "renamed")), pull(@phone, after: 3)["records"]
    assert_nil SyncedRecord.find_by!(record_id: record_id("entry")).sealed
  end

  test "a deleted record can come back, and a record never seen can arrive deleted" do
    push(@phone, [ deleted("entry") ], after: 0)

    assert_equal({ "head" => 2 }, push(@phone, [ record("entry") ], after: 1))
    assert_equal as_pulled(record("entry")), everything(@phone)["records"]
  end

  test "the two stores have their own lines of changes" do
    push(@phone, [ record("same id", "in the garage"), record("car") ], after: 0)

    assert_equal({ "head" => 1 }, push(@phone, [ record("same id", "in memory") ], after: 0, store: "memory"))

    assert_equal as_pulled(record("same id", "in the garage"), record("car")), everything(@phone)["records"]
    assert_equal as_pulled(record("same id", "in memory")), everything(@phone, store: "memory")["records"]
  end

  test "any other store is not found" do
    %w[cars garage2 key].each do |store|
      get "/sync/#{store}", params: { key_id: @key_id, after: 0 }, headers: bearer(@phone)
      assert_response :not_found
    end
    push(@phone, [ record("car") ], after: 0, store: "cars")
    assert_response :not_found
  end

  test "a phone that has not seen every change is behind and stores nothing" do
    push(@phone, [ record("car"), record("entry") ], after: 0)

    body = push(@tablet, [ record("car", "from the tablet"), record("new") ], after: 1)

    assert_response :conflict
    assert_equal({ "error" => "behind", "head" => 2 }, body)
    assert_equal as_pulled(record("car"), record("entry")), everything(@phone)["records"]
  end

  test "a wrong key id or a head past the newest change starts over and stores nothing" do
    push(@phone, [ record("car") ], after: 0)
    answers = [ push(@phone, [ record("new") ], after: 1, key_id: SecureRandom.uuid), push(@phone, [ record("new") ], after: 2), push(@phone, [ record("new") ], after: 10**30), push(@phone, [ record("new") ], after: 0, key_id: SecureRandom.uuid) ]

    assert_response :conflict
    assert_equal [ { "error" => "start_over" } ] * 4, answers
    assert_equal 1, SyncedRecord.count
  end

  test "a head past the newest change makes each phone of the user start over, and no one else's" do
    push(@phone, [ record("car") ], after: 0)
    strangers_key = ask_key(@stranger)

    [ -> { pull(@phone, after: 2) }, -> { push(@phone, [ record("new") ], after: 2) } ].each do |went_back|
      before = ask_key(@tablet)
      went_back.call

      assert_equal({ "error" => "start_over" }, pull(@tablet, after: 1, key_id: before.fetch("key_id")))
      assert_equal before.except("key_id"), ask_key(@tablet).except("key_id")
      assert_equal as_pulled(record("car")), everything(@tablet)["records"]
    end
    assert_equal strangers_key, ask_key(@stranger)
  end

  test "a head past the newest change under a wrong key id leaves the key id as it is" do
    push(@phone, [ record("car") ], after: 0)
    pull(@phone, after: 2, key_id: SecureRandom.uuid)
    pull(@phone, after: 2, key_id: key_id_of(@stranger))

    assert_equal @key_id, key_id_of(@phone)
  end

  test "one user's key id, records, counts, and pushes never touch another user's" do
    push(@stranger, [ record("car", "theirs"), record("entry", "theirs") ], after: 0)

    assert_equal({ "head" => 0, "more" => false, "records" => [] }, everything(@phone))
    assert_equal({ "head" => 1 }, push(@phone, [ record("car", "mine") ], after: 0))
    push(@phone, [ deleted("entry") ], after: 1)
    assert_equal as_pulled(record("car", "theirs"), record("entry", "theirs")), everything(@stranger)["records"]
    assert_equal as_pulled(record("car", "mine"), deleted("entry")), everything(@phone)["records"]

    their_key_id = key_id_of(@stranger)
    assert_equal({ "error" => "start_over" }, pull(@phone, after: 0, key_id: their_key_id))
    assert_equal({ "error" => "start_over" }, push(@phone, [ record("car") ], after: 2, key_id: their_key_id))
  end

  test "another user's full store does not fill this one" do
    fill(@stranger, 2, size: ChangeLine::MAX_BYTES / 2)

    push(@phone, [ record("car") ], after: 0)

    assert_response :ok
  end

  test "a user id in the request is refused, and one in the query picks nobody" do
    post "/sync/garage", params: { key_id: @key_id, after: 0, records: [ record("car") ], user_id: user_of(@stranger).id }, headers: bearer(@phone), as: :json
    assert_response :bad_request

    get "/sync/garage", params: { key_id: @key_id, after: 0, user_id: user_of(@stranger).id }, headers: bearer(@phone)
    assert_response :ok
    assert_equal 0, SyncedRecord.count
  end

  test "a store is full past 20,000,000 sealed bytes, and a replaced record gives its bytes back" do
    chunk = 100_000
    fill(@phone, ChangeLine::MAX_BYTES / chunk - 1, size: chunk)
    newest = SyncedRecord.maximum(:number)

    assert full?(push(@phone, [ record("last", size: chunk), record("over") ], after: newest))
    assert_equal newest, SyncedRecord.count
    push(@phone, [ record("last", size: chunk) ], after: newest)
    assert_response :ok
    assert full?(push(@phone, [ record("over") ], after: newest + 1))

    push(@phone, [ record("filler-1", size: chunk - SMALLEST), record("over") ], after: newest + 1)
    assert_response :ok
    assert_equal ChangeLine::MAX_BYTES, SyncedRecord.sum("octet_length(sealed)")
  end

  test "a store is full past 50,000 rows, deleted ones included, and still takes a change to a row it has" do
    fill(@phone, ChangeLine::MAX_ROWS - 1)
    SyncedRecord.where(number: ..1_000).update_all(sealed: nil)
    newest = ChangeLine::MAX_ROWS - 1

    assert full?(push(@phone, [ record("last"), deleted("over") ], after: newest))
    push(@phone, [ record("last") ], after: newest)
    assert_response :ok
    assert full?(push(@phone, [ deleted("over") ], after: newest + 1))
    assert_equal({ "head" => newest + 2 }, push(@phone, [ deleted("filler-2000") ], after: newest + 1))
    assert_equal ChangeLine::MAX_ROWS, SyncedRecord.count
  end

  test "the longest and the most records are stored" do
    push(@phone, [ record("long", size: 131_072) ], after: 0)
    assert_response :ok

    assert_equal({ "head" => 201 }, push(@phone, 200.times.map { record("entry-#{it}") }, after: 1))
  end

  test "a push that is not valid is refused with its reason and stores nothing" do
    valid = { key_id: @key_id, after: 0, records: [ record("car") ] }
    id = record_id("car")
    {
      "an unknown field" => valid.merge(store: "garage"),
      "no key id" => valid.except(:key_id),
      "a key id that is no UUID" => valid.merge(key_id: "#{@key_id}\n"),
      "no after" => valid.except(:after),
      "a negative after" => valid.merge(after: -1),
      "an after in text" => valid.merge(after: "0"),
      "an after with a fraction" => valid.merge(after: 0.5),
      "no records" => valid.except(:records),
      "records that are no list" => valid.merge(records: record("car")),
      "0 records" => valid.merge(records: []),
      "201 records" => valid.merge(records: 201.times.map { record("entry-#{it}") }),
      "the same id twice" => valid.merge(records: [ record("car"), record("other"), deleted("car") ]),
      "a record that is no object" => valid.merge(records: [ id ]),
      "a record with no sealed" => valid.merge(records: [ { id: } ]),
      "a record with no id" => valid.merge(records: [ { sealed: nil } ]),
      "a record with one more field" => valid.merge(records: [ record("car").merge(number: 1) ]),
      "an id of 21 characters" => valid.merge(records: [ { id: id.first(21), sealed: nil } ]),
      "an id of 23 characters" => valid.merge(records: [ { id: "#{id}A", sealed: nil } ]),
      "an id in plain base64" => valid.merge(records: [ { id: "#{id.first(21)}+", sealed: nil } ]),
      "an id with a line break" => valid.merge(records: [ { id: "#{id}\n", sealed: nil } ]),
      "sealed false" => valid.merge(records: [ { id:, sealed: false } ]),
      "sealed empty" => valid.merge(records: [ { id:, sealed: "" } ]),
      "sealed with a line break" => valid.merge(records: [ { id:, sealed: "#{sealed("car")}\n" } ]),
      "sealed with no padding" => valid.merge(records: [ { id:, sealed: sealed("car").delete("=") } ]),
      "sealed in base64url" => valid.merge(records: [ { id:, sealed: "_-" * 22 } ]),
      "28 sealed bytes" => valid.merge(records: [ { id:, sealed: [ "x" * 28 ].pack("m0") } ]),
      "131,073 sealed bytes" => valid.merge(records: [ record("car", size: 131_073) ])
    }.each do |what, body|
      post "/sync/garage", params: body, headers: bearer(@phone), as: :json

      assert_equal [ 400, %w[error], String ], [ response.status, response.parsed_body.keys, response.parsed_body["error"].class ], what
    end
    assert_equal 0, SyncedRecord.count
  end

  test "a body that is no JSON object is refused" do
    [ "{\"key_id\":", "[1]", "\"text\"", "", "{\"key_id\":\"\xFF\"}" ].each do |body|
      post "/sync/garage", params: body.dup, headers: bearer(@phone).merge("CONTENT_TYPE" => "application/json")

      assert_equal [ 400, %w[error] ], [ response.status, response.parsed_body.keys ], body.inspect
    end
  end

  test "an install with no user can neither push nor pull" do
    lone = register

    [ push(lone, [ record("car") ], after: 0, key_id: @key_id), pull(lone, after: 0, key_id: @key_id) ].each { assert_equal({ "error" => "not_signed_in" }, it) }
    assert_response :forbidden
  end

  test "an unknown token is unauthorized for each sync request" do
    push("unknown", [ record("car") ], after: 0, key_id: @key_id)
    assert_response :unauthorized
    pull("unknown", after: 0, key_id: @key_id)
    assert_response :unauthorized
    ask_key("unknown")
    assert_response :unauthorized
  end

  test "each request logs its store, its outcome, and its counts" do
    log = capture_log do
      push(@phone, [ record("car"), deleted("entry") ], after: 0, key_id: @key_id)
      push(@phone, [ record("car") ], after: 0, key_id: @key_id, store: "garage")
      pull(@phone, after: 0, key_id: @key_id)
      pull(@phone, after: 9, key_id: @key_id, store: "memory")
      pull(@phone, after: 0, key_id: @key_id, store: "memory")
    end

    [
      "synced_records store=garage outcome=pushed records=2 deleted=1 status=200",
      "synced_records store=garage outcome=refused why=behind status=409",
      "synced_records store=garage outcome=pulled records=2 more=false status=200",
      "synced_records store=memory outcome=refused why=went_back status=409",
      "synced_records store=memory outcome=refused why=start_over status=409"
    ].each { assert_equal 1, log.scan(it).size, it }
  end
end
