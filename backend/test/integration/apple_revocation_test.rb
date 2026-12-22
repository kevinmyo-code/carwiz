require "test_helper"

class AppleRevocationTest < ActionDispatch::IntegrationTest
  include SignInFlow
  include AppleId
  include CapturedLog
  include DeletionRace

  setup do
    use_fake_providers
    use_fake_apple
    serve_keys
    @token = register
  end

  teardown do
    restore_providers
    restore_apple
  end

  def signed_in_with_apple(**)
    apple_sign_in(@token, **)
    assert_response :ok
    asked_of_apple
  end

  def delete_account
    delete "/account", headers: bearer(@token)
    assert_response :no_content
    assert_equal 0, User.count
  end

  def revoked = asked_of_apple.each { assert_equal "/auth/revoke", it[:path] }.map { it[:form]["token"] }

  test "deleting the account revokes the token that apple handed out at sign-in" do
    signed_in_with_apple(refresh_token: "refresh-1")
    apple_revokes

    log = capture_log { delete_account }

    asked = asked_of_apple.sole
    claims, = claims_of_secret(asked[:form].delete("client_secret"))
    assert_equal [ TEAM_ID, APPLE_CLIENT ], claims.values_at("iss", "sub")
    assert_equal [ "/auth/revoke", "application/x-www-form-urlencoded" ], asked.values_at(:path, :type)
    assert_equal({ "client_id" => APPLE_CLIENT, "token" => "refresh-1", "token_type_hint" => "refresh_token" }, asked[:form])
    assert_equal 0, AppleRevocation.count
    assert_includes log, "apple_revoke outcome=revoked"
  end

  test "the newest sign-in's token is the one revoked" do
    signed_in_with_apple(refresh_token: "refresh-1")
    signed_in_with_apple(refresh_token: "refresh-2")
    apple_revokes

    delete_account

    assert_equal [ "refresh-2" ], revoked
  end

  test "with apple down the account is still deleted, and the daily run revokes the token" do
    signed_in_with_apple(refresh_token: "refresh-1")
    apple_fails
    delete_account
    assert_equal [ "refresh-1" ], revoked

    apple_fails
    DailyExpiry.run_once
    assert_equal [ [ "refresh-1" ], 1 ], [ revoked, AppleRevocation.count ]

    apple_revokes
    DailyExpiry.run_once
    assert_equal [ [ "refresh-1" ], 0 ], [ revoked, AppleRevocation.count ]

    DailyExpiry.run_once
    assert_empty revoked
  end

  test "a revoke that apple refuses stays queued, and the account is still deleted" do
    %w[invalid_request invalid_client].each do |error|
      @token = register
      signed_in_with_apple(sub: error)
      apple_refuses(error)

      log = capture_log { delete_account }

      assert_includes log, "apple_id call=revoke status=400 error=#{error}"
    end
    assert_equal 2, AppleRevocation.count
  end

  test "a queued token holds nothing that names the user" do
    signed_in_with_apple(sub: "subject-sentinel", refresh_token: "refresh-sentinel")
    user_id = User.sole.id
    apple_fails

    delete_account

    row = AppleRevocation.connection.select_value("SELECT apple_revocations::text FROM apple_revocations")
    assert_equal %w[created_at id sealed_token], AppleRevocation.column_names.sort
    [ user_id, "subject-sentinel", "refresh-sentinel" ].each { assert_not_includes row, it }
  end

  test "a daily run skips a token that apple refuses, and stops when apple is down" do
    queue("refused", "good", "later", "last")
    apple_refuses("invalid_request")
    apple_revokes
    apple_fails

    DailyExpiry.run_once

    assert_equal %w[refused good later], revoked
    assert_equal 3, AppleRevocation.count
  end

  test "a queued token that no longer opens is dropped with an error, and the next one is still revoked" do
    AppleRevocation.create!(sealed_token: "sealed-under-another-key")
    queue("good")
    apple_revokes

    log = capture_log { DailyExpiry.run_once }

    assert_equal [ [ "good" ], 0 ], [ revoked, AppleRevocation.count ]
    assert_includes log, "apple_revoke outcome=dropped why=does_not_open"
  end

  test "a token that two runs revoke at once ends revoked once and dropped" do
    queue("refresh-1")
    seen_by_both = Array.new(2) { AppleRevocation.sole }
    2.times { apple_revokes }

    seen_by_both.each { AppleRevoker.revoke_now(it) }

    assert_equal [ %w[refresh-1 refresh-1], 0 ], [ revoked, AppleRevocation.count ]
  end

  test "without a key queued tokens wait for one" do
    signed_in_with_apple(refresh_token: "refresh-1")
    without_apple_key

    delete_account
    DailyExpiry.run_once

    assert_equal [ [], 1 ], [ revoked, AppleRevocation.count ]
  end

  test "an apple account with no token kept is still deleted, and the log says so" do
    signed_in_with_apple
    User.sole.update!(sealed_apple_token: nil)

    log = capture_log { delete_account }

    assert_includes log, "apple_revoke skipped why=no_token_kept"
    assert_equal [ [], 0 ], [ revoked, AppleRevocation.count ]
  end

  test "deleting a google account asks apple nothing" do
    sign_in(@token)

    log = capture_log { delete_account }

    assert_equal [ [], 0 ], [ revoked, AppleRevocation.count ]
    assert_not_includes log, "apple_revoke"
  end

  test "signing out and Delete my data revoke nothing, and the account can still be revoked later" do
    signed_in_with_apple(refresh_token: "refresh-1")
    delete "/sign_in", headers: bearer(@token)
    assert_response :no_content
    delete "/install", headers: bearer(@token)
    assert_response :no_content
    assert_equal [ [], 0 ], [ revoked, AppleRevocation.count ]

    @token = register
    signed_in_with_apple(refresh_token: "refresh-2")
    apple_revokes
    delete_account
    assert_equal [ "refresh-2" ], revoked
  end

  test "a sign-in that loses its user to a deletion makes a new user that keeps the token" do
    signed_in_with_apple(refresh_token: "refresh-1")
    old = User.sole.id
    second = register
    apple_grants("apple-subject", "refresh-2")

    user_deleted_before_the_link { sign_in(second, provider: "apple", sub: "apple-subject", authorization_code: CODE) }

    assert_response :ok
    assert_not_equal old, response.parsed_body["user_id"]
    asked_of_apple
    apple_revokes
    @token = second
    delete_account
    assert_equal [ "refresh-2" ], revoked
  end

  def queue(*tokens) = tokens.each { |token| AppleRevocation.create!(sealed_token: AppleTokenSeal.seal(token)) }
end
