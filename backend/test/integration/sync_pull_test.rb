require "test_helper"

class SyncPullTest < ActionDispatch::IntegrationTest
  include SyncRequests

  setup do
    @phone, @tablet = 2.times.map { signed_in("mine") }
    @key_id = key_id_of(@phone)
  end

  def ask(after) = pull(@phone, after:, key_id: @key_id)

  def move(*names)
    push(@tablet, names.map { record(it, "moved") }, after: SyncedRecord.maximum(:number), key_id: @key_id)
    assert_response :ok
  end

  def pages_from(after)
    pages = [ ask(after) ]
    pages << ask(pages.last["head"]) while pages.last["more"]
    pages
  end

  def newest_of(pages) = pages.flat_map { it["records"] }.to_h { it.values_at("id", "sealed") }

  def stored = SyncedRecord.all.to_h { [ it.record_id, it.sealed && [ it.sealed ].pack("m0") ] }

  def pull_with_a_move(names, after_statement:)
    statements = 0
    listener = lambda do |*, payload|
      next unless payload[:sql].include?("synced_records") && (statements += 1) == after_statement
      records = names.map { { record_id: record_id(it), sealed: "moved" * 10 } }
      ChangeLine.new(user_of(@tablet), "garage").push(key_id: @key_id, after: SyncedRecord.maximum(:number), records:)
    end
    page = ActiveSupport::Notifications.subscribed(listener, "sql.active_record") { ask(0) }
    [ page, statements >= after_statement ]
  end

  test "a page holds 200 records, and the phone asks on until there are no more" do
    fill(@phone, 401)

    pages = pages_from(0)

    assert_equal [ [ 200, true, 200 ], [ 400, true, 200 ], [ 401, false, 1 ] ], pages.map { [ it["head"], it["more"], it["records"].size ] }
    assert_equal stored, newest_of(pages)
  end

  test "a page that ends with the newest record says there are no more" do
    fill(@phone, 200)

    assert_equal [ 200, false ], ask(0).values_at("head", "more")
    assert_equal "no-store", response.headers["Cache-Control"]
    assert_equal({ "head" => 200, "more" => false, "records" => [] }, ask(200))
  end

  test "a page stops after the record that takes it past 1,000,000 sealed bytes" do
    fill(@phone, 25, size: 100_000)

    assert_equal [ [ 11, true, 11 ], [ 22, true, 11 ], [ 25, false, 3 ] ], pages_from(0).map { [ it["head"], it["more"], it["records"].size ] }
  end

  test "deleted records count toward a page's records and not its bytes" do
    fill(@phone, 12, size: 100_000)
    SyncedRecord.where(number: 1..2).update_all(sealed: nil)

    page = ask(0)

    assert_equal [ 12, false ], page.values_at("head", "more")
    assert_equal [ nil, nil ], page["records"].first(2).map { it["sealed"] }
  end

  test "a record larger than the page's bytes is still sent" do
    fill(@phone, 2, size: ChangeLine::PAGE_BYTES + 1)

    assert_equal [ 1, 1, true ], ask(0).then { [ it["head"], it["records"].size, it["more"] ] }
  end

  test "a page loads no bytes of the records it leaves out" do
    fill(@phone, 30, size: 100_000)
    loaded = []
    listener = ->(*, payload) { loaded << payload[:row_count] if payload[:sql].include?("sealed") }

    ActiveSupport::Notifications.subscribed(listener, "sql.active_record") { ask(0) }

    assert_equal [ 11 ], loaded
  end

  test "records that move between two pages reach the phone with their new content" do
    fill(@phone, 250)

    first = ask(0)
    move("filler-3", "filler-230")
    pages = [ first, *pages_from(first["head"]) ]

    assert_equal 252, pages.last["head"]
    assert_equal stored, newest_of(pages)
  end

  test "a record that moves between two statements of a pull is never covered by a head that left it out" do
    [ %w[filler-1], %w[filler-2 filler-3], %w[filler-1 filler-2 filler-3] ].product([ 1, 2 ]).each do |names, after_statement|
      SyncedRecord.delete_all
      fill(@phone, 3)

      page, moved = pull_with_a_move(names, after_statement:)

      assert moved
      assert_equal stored, newest_of([ page, *pages_from(page["head"]) ]), "#{names} moved after statement #{after_statement}"
    end
  end

  test "a record that arrives between two statements of a pull is sent or counted as more" do
    [ 1, 2 ].each do |after_statement|
      SyncedRecord.delete_all
      fill(@phone, 200)

      page, arrived = pull_with_a_move(%w[new], after_statement:)

      assert arrived
      assert_equal [ 200, after_statement == 1 ], page.values_at("head", "more")
    end
  end

  test "a wrong key id, no key at all, or a head past the newest change starts over" do
    fill(@phone, 2)
    other = signed_in("no key yet")

    assert_equal [ { "error" => "start_over" } ] * 3, [ pull(@phone, after: 0, key_id: SecureRandom.uuid), pull(other, after: 0, key_id: @key_id), ask(3) ]
    assert_response :conflict
  end

  test "a missing or malformed after or key id is refused with its reason" do
    [
      { key_id: @key_id }, { after: 0 }, { key_id: @key_id, after: "" }, { key_id: @key_id, after: -1 }, { key_id: @key_id, after: "1.5" },
      { key_id: @key_id, after: "0x1" }, { key_id: @key_id, after: "1\n" }, { key_id: @key_id, after: [ 1 ] }, { key_id: "key", after: 0 }, { key_id: [ @key_id ], after: 0 }
    ].each do |query|
      get "/sync/garage", params: query, headers: bearer(@phone)

      assert_equal [ 400, %w[error] ], [ response.status, response.parsed_body.keys ], query.inspect
    end

    get "/sync/garage?after=0&key_id=%FF", headers: bearer(@phone)
    assert_equal [ 400, %w[error] ], [ response.status, response.parsed_body.keys ]
  end
end
