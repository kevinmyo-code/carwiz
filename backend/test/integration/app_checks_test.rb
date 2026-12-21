require "test_helper"

class AppChecksTest < ActionDispatch::IntegrationTest
  include AppCheckFlow
  include SignInFlow
  include DeletionRace

  setup { @token = register }

  test "a genuine iPhone passes end to end, and is offered no further check" do
    assert_equal({ "outcome" => "passed" }, prove_iphone(@token))

    assert_response :ok
    check = check_of(@token)
    assert_equal [ "ios", "passed", [] ], [ check.platform, check.outcome, check.reasons ]
    assert_equal({ "environment" => "production", "validation_category" => 2, "bundle_version" => "42" }, check.evidence)
    assert_not_includes ask_keys(@token), "app_check"
  end

  test "an iPhone's attestation for another app is a failure with its reason" do
    assert_equal({ "outcome" => "failed" }, prove_iphone(@token, app_id: "ABCDE12345.com.example.other"))
    assert_equal [ "failed", %w[wrong_app] ], judged(@token)
  end

  test "the nonce is 43 characters and the SHA-256 of the challenge" do
    offer = offer_to(@token)

    assert_match(/\A[A-Za-z0-9_-]{43}\z/, offer["nonce"])
    assert_equal OpenSSL::Digest::SHA256.digest(offer["challenge"]), nonce_bytes(offer)
  end

  test "a phone that could not make a proof is undecided in its own word, which never reads as the backend's" do
    { "android" => "api_not_available", "ios" => "google_refused" }.each do |platform, why|
      token = Install.register.last

      assert_equal({ "outcome" => "undecided" }, report(token, why, platform:))
      assert_equal [ "undecided", [ "phone_#{why}" ] ], judged(token)
    end
  end

  test "a proof from a platform that is not set up is undecided and google is not asked" do
    offer = offer_to(@token)
    set_up_app_check(android: false)

    assert_equal({ "outcome" => "undecided" }, prove(@token, { platform: "android", challenge: offer["challenge"], integrity_token: "t" }))
    assert_equal [ "undecided", %w[not_set_up] ], judged(@token)
    assert_empty @google.requests
  end

  test "a backend from before the check can still delete an install that has one" do
    install = Install.authenticate(@token)
    install.create_app_check!(platform: "ios", outcome: :undecided, reasons: %w[phone_gave_up], evidence: {}, checked_at: Time.current)

    Install.where(id: install.id).delete_all

    assert_equal 0, AppCheck.count
  end

  test "a pass survives a later failure, and the answer says it still stands" do
    offer = offer_to(@token)
    prove_iphone(@token, offer:)
    passed_at = check_of(@token).checked_at

    travel(5.minutes) { assert_equal({ "outcome" => "passed" }, report(@token, "gave_up", challenge: offer["challenge"])) }

    check = check_of(@token)
    assert_equal [ "ios", "passed", [], passed_at ], [ check.platform, check.outcome, check.reasons, check.checked_at ]
  end

  test "a check that did not pass is replaced by the next one" do
    offer = offer_to(@token)
    report(@token, "gave_up", challenge: offer["challenge"])
    prove_iphone(@token, offer:, counter: 1)
    assert_equal [ "failed", %w[counter_not_zero] ], judged(@token)

    prove_iphone(@token, offer:)

    assert_equal [ "passed", [] ], judged(@token)
    assert_equal 1, AppCheck.count
  end

  test "a challenge that is another install's, expired, tampered with, or made for something else records nothing" do
    challenge = offer_to(@token)["challenge"]
    install_id = Install.authenticate(@token).id
    refused = {
      "another install's" => offer_to(register)["challenge"],
      "tampered" => challenge.sub(/\A./) { it == "a" ? "b" : "a" },
      "cut" => challenge.chop,
      "junk" => "junk",
      "another purpose" => Rails.application.message_verifier(:app_check).generate(install_id, purpose: :other)
    }

    refused.each { |name, value| assert_refused(value, name) }
    travel(10.minutes + 1.second) { assert_refused(challenge, "expired") }
    travel(9.minutes) { assert_equal({ "outcome" => "undecided" }, report(@token, "gave_up", challenge:)) }
  end

  def assert_refused(challenge, name)
    report(@token, "gave_up", challenge:)

    assert_response :bad_request, name
    assert_kind_of String, response.parsed_body["error"], name
    assert_equal 0, AppCheck.count, name
  end

  test "a malformed body is a bad request and records nothing" do
    challenge = offer_to(@token)["challenge"]
    android = { platform: "android", challenge:, integrity_token: "t" }
    ios = { platform: "ios", challenge:, key_id: Base64.strict_encode64("k" * 32), attestation: Base64.strict_encode64("a") }
    unproven = { platform: "ios", challenge:, unproven: "gave_up" }
    {
      "nothing" => {},
      "no platform" => android.except(:platform),
      "another platform" => android.merge(platform: "web"),
      "no challenge" => android.except(:challenge),
      "a challenge that is not text" => android.merge(challenge: [ challenge ]),
      "a long challenge" => android.merge(challenge: "c" * 1_025),
      "no proof" => android.except(:integrity_token),
      "two proofs" => android.merge(unproven: "gave_up"),
      "an unknown field" => android.merge(extra: 1),
      "the other platform's proof" => android.merge(platform: "ios"),
      "an empty token" => android.merge(integrity_token: ""),
      "a long token" => android.merge(integrity_token: "t" * 32_769),
      "no key id" => ios.except(:key_id),
      "a key id of 31 bytes" => ios.merge(key_id: Base64.strict_encode64("k" * 31)),
      "a key id in the other alphabet" => ios.merge(key_id: Base64.urlsafe_encode64("\xFF" * 32)),
      "an attestation that is not Base64" => ios.merge(attestation: "not base64!"),
      "a long attestation" => ios.merge(attestation: "A" * 32_772),
      "an empty reason" => unproven.merge(unproven: ""),
      "a long reason" => unproven.merge(unproven: "a" * 41),
      "a reason with other characters" => unproven.merge(unproven: "Gave up\n"),
      "a reason that is not text" => unproven.merge(unproven: { a: 1 })
    }.each do |name, body|
      AddressRateLimit::STORE.clear
      prove(@token, body)

      assert_response :bad_request, name
      assert_kind_of String, response.parsed_body["error"], name
    end
    assert_equal 0, AppCheck.count
    assert_empty @google.requests
  end

  test "an unknown install is unauthorized" do
    post "/app_checks", params: { platform: "ios", challenge: "c", unproven: "gave_up" }, headers: bearer("not-a-token"), as: :json

    assert_response :unauthorized
  end

  test "an install gets 20 checks an hour and an address 60" do
    installs = 4.times.map { Install.register.last }
    prove_junk = ->(token, address = "198.51.100.7") do
      post "/app_checks", params: {}, headers: bearer(token).merge("REMOTE_ADDR" => address), as: :json
      response.status
    end

    assert_equal [ 400 ] * 20 + [ 429 ], 21.times.map { prove_junk.(@token, "203.0.113.9") }
    assert_equal({ "error" => "too_many_app_checks" }, response.parsed_body)
    assert_equal [ 400 ] * 60, installs.first(3).flat_map { |token| 20.times.map { prove_junk.(token) } }
    assert_equal 429, prove_junk.(installs.last)
    assert_equal 400, prove_junk.(installs.last, "203.0.113.10")
  end

  test "deleting the install deletes its check and leaves another's" do
    other = register
    [ @token, other ].each { report(it, "gave_up") }

    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal [ Install.authenticate(other).id ], AppCheck.pluck(:install_id)
  end

  test "deleting the account deletes its installs' checks" do
    use_fake_providers
    serve_keys
    report(@token, "gave_up")
    sign_in(@token)

    delete "/account", headers: bearer(@token)

    assert_response :no_content
    assert_equal 0, AppCheck.count
  ensure
    restore_providers
  end

  test "a proof that arrives as its install is deleted is unauthorized and leaves no row" do
    challenge = offer_to(@token)["challenge"]

    deleted_after_authentication { post "/app_checks", params: { platform: "ios", challenge:, unproven: "gave_up" }, headers: bearer(@token), as: :json }

    assert_response :unauthorized
    assert_equal 0, AppCheck.count
  end
end
