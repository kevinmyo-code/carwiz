require "test_helper"

class AccountDeletionTest < ActionDispatch::IntegrationTest
  include SignInFlow
  include DeletionRace
  include SyncRequests

  TABLES = [ UsageTurn, CallTranscript, DiagnosticLog, KnowledgeLookupHour, PushRegistration, WatchedCar ].freeze

  setup do
    use_fake_providers
    serve_keys
    @phone, @tablet, @stranger = 3.times.map { register }
    @user_id = [ @phone, @tablet ].map { sign_in(it, sub: "mine")["user_id"] }.uniq.sole
    @stranger_id = sign_in(@stranger, sub: "theirs")["user_id"]
    [ @phone, @tablet, @stranger ].each { use(it) }
  end

  teardown { restore_providers }

  def use(token)
    post "/usage/turns", params: { turn_id: "turn-1", kind: "alert" }, headers: bearer(token), as: :json
    post "/call_transcripts", params: { call_id: "call-1", started_at: "2026-12-21T09:00:00Z", length_ms: 1_000, app_version: "0.4.1", platform: "android", tools: [], turns: [ { who: "user", at_ms: 1, text: "hi", photo: false } ] }, headers: bearer(token), as: :json
    assert_response :created
    post "/diagnostic_logs", params: { batch_id: "batch-0001", app_version: "0.6.0", platform: "android", dropped: 0, lines: [ { at: "2026-12-21T09:00:00Z", topic: "ble", line: "connect" } ] }, headers: bearer(token), as: :json
    assert_response :created
    put "/push_registration", params: { token: "fcm-#{token}", platform: "android", time_zone: "America/Chicago", app_version: "0.6.0", recall_alerts: true, cars: [ { make: "Ford", model: "F-150", model_year: 2015 } ] }, headers: bearer(token), as: :json
    assert_response :no_content
    Install.authenticate(token).count_knowledge_lookup(at: Time.current)
  end

  def rows_of(token)
    install_id = Install.find_by(token_digest: Install.digest(token))&.id
    [ install_id ? 1 : 0, *TABLES.map { it.where(install_id:).count } ]
  end

  test "deleting the account deletes the user and every install linked to it, with their data" do
    delete "/account", headers: bearer(@phone)

    assert_response :no_content
    assert_not User.exists?(@user_id)
    assert_equal [ [ 0 ] * (TABLES.size + 1) ] * 2, [ rows_of(@phone), rows_of(@tablet) ]
    get "/install", headers: bearer(@tablet)
    assert_response :unauthorized
  end

  test "deleting one account leaves another user's account and data" do
    delete "/account", headers: bearer(@phone)

    assert User.exists?(@stranger_id)
    assert_equal [ 1 ] * (TABLES.size + 1), rows_of(@stranger)
    get "/profile", headers: bearer(@stranger)
    assert_equal @stranger_id, response.parsed_body["user_id"]
  end

  test "deleting an account's last install keeps the account, so its owner can sign in again" do
    delete "/install", headers: bearer(@stranger)

    assert_response :no_content
    assert_equal @stranger_id, sign_in(register, sub: "theirs")["user_id"]
  end

  test "an install that signed out keeps its data when the account is deleted" do
    delete "/sign_in", headers: bearer(@tablet)

    delete "/account", headers: bearer(@phone)

    assert_equal [ 1 ] * (TABLES.size + 1), rows_of(@tablet)
  end

  test "a user id in the request does not pick the account" do
    delete "/account", params: { user_id: @stranger_id }, headers: bearer(@phone), as: :json

    assert_not User.exists?(@user_id)
    assert User.exists?(@stranger_id)
  end

  test "an install that is not signed in cannot delete an account" do
    lone = register

    delete "/account", headers: bearer(lone)

    assert_response :forbidden
    assert_equal({ "error" => "not_signed_in" }, response.parsed_body)
    assert_equal 2, User.count
  end

  test "a delete whose install is deleted after its token is checked is unauthorized and deletes nothing more" do
    deleted_after_authentication { delete "/account", headers: bearer(@phone) }

    assert_response :unauthorized
    assert User.exists?(@user_id)
    assert_equal [ 1 ] * (TABLES.size + 1), rows_of(@tablet)
  end

  test "deleting the account deletes its key and its synced records, and leaves another user's" do
    [ @phone, @stranger ].each do |token|
      push(token, [ record("car"), deleted("entry") ], after: 0)
      push(token, [ record("fact") ], after: 0, store: "memory")
      assert_response :ok
    end

    delete "/account", headers: bearer(@phone)

    assert_equal [ [ @stranger_id ], [ @stranger_id ] * 3 ], [ SyncKey.pluck(:user_id), SyncedRecord.pluck(:user_id) ]
  end

  test "the same account signs in as a new user after it is deleted" do
    delete "/account", headers: bearer(@phone)
    fresh = register

    body = sign_in(fresh, sub: "mine")

    assert body["new_user"]
    assert_not_equal @user_id, body["user_id"]
  end
end
