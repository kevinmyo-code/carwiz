require "test_helper"

class SyncKeysTest < ActionDispatch::IntegrationTest
  include SyncRequests
  include CapturedLog
  include DeletionRace

  setup do
    @phone, @tablet = 2.times.map { signed_in("mine") }
    @stranger = signed_in("theirs")
  end

  def with_secret(secret)
    kept = Rails.configuration.x.sync_key_secret
    Rails.configuration.x.sync_key_secret = secret
    yield
  ensure
    Rails.configuration.x.sync_key_secret = kept
  end

  test "the first ask makes a key of 32 random bytes that no cache may keep" do
    body = ask_key(@phone)

    assert_response :ok
    assert_equal "no-store", response.headers["Cache-Control"]
    assert_equal %w[key key_id user_id], body.keys.sort
    assert_equal user_of(@phone).id, body["user_id"]
    assert_equal 32, body["key"].unpack1("m0").bytesize
  end

  test "each install of one user gets the same key, and another user gets a different one" do
    mine = ask_key(@phone)

    assert_equal [ mine, mine ], [ ask_key(@phone), ask_key(@tablet) ]
    theirs = ask_key(@stranger)
    %w[user_id key_id key].each { assert_not_equal mine[it], theirs[it] }
    assert_equal 2, SyncKey.count
  end

  test "the stored column holds the key in no readable form" do
    encoded = ask_key(@phone)["key"]
    key = encoded.unpack1("m0")

    stored = SyncKey.sole.wrapped_key
    readings = [ stored, *stored.split("--").map { it.unpack1("m") } ].map(&:b)

    readings.product([ key, encoded, key.unpack1("H*") ]).each { |reading, form| assert_not reading.include?(form.b) }
  end

  test "a wrapped key copied onto another user's row does not open" do
    [ @phone, @stranger ].each { ask_key(it) }
    copied = SyncKey.find_by!(user: user_of(@phone)).wrapped_key
    SyncKey.find_by!(user: user_of(@stranger)).update!(wrapped_key: copied)

    body = ask_key(@stranger)

    assert_response :service_unavailable
    assert_equal({ "error" => "sync_not_configured" }, body)
  end

  test "without the secret there is no key and none is made" do
    with_secret(nil) do
      assert_equal({ "error" => "sync_not_configured" }, ask_key(@phone))
      assert_response :service_unavailable
    end

    assert_equal 0, SyncKey.count
  end

  test "a wrong secret answers 503, keeps the stored key, and logs one error that names no user and no key" do
    given = ask_key(@phone)
    stored = SyncKey.sole.attributes

    log = with_secret("w" * 32) do
      capture_log do
        assert_equal({ "error" => "sync_not_configured" }, ask_key(@phone))
        assert_response :service_unavailable
      end
    end

    assert_equal 1, log.scan("sync_keys outcome=refused why=secret_does_not_open_the_stored_key status=503").size
    [ *given.values, stored["wrapped_key"] ].each { assert_not_includes log, it }
    assert_equal stored, SyncKey.sole.attributes
    assert_equal given, ask_key(@phone)
  end

  test "a key id rotated by the runbook keeps the key" do
    before = ask_key(@phone)

    SyncKey.connection.execute("UPDATE sync_keys SET id = gen_random_uuid();")

    after = ask_key(@phone)
    assert_equal before.values_at("user_id", "key"), after.values_at("user_id", "key")
    assert_not_equal before["key_id"], after["key_id"]
  end

  test "an install with no user gets no key" do
    body = ask_key(register)

    assert_response :forbidden
    assert_equal({ "error" => "not_signed_in" }, body)
  end

  test "an install deleted or signed out after its token is checked gets no key" do
    deleted_after_authentication { ask_key(@phone) }
    assert_response :unauthorized

    changed_after_authentication(:sign_out) { ask_key(@tablet) }
    assert_response :forbidden

    assert_equal 0, SyncKey.count
  end
end
