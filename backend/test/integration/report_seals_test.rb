require "test_helper"

class ReportSealsTest < ActionDispatch::IntegrationTest
  include CapturedLog

  FINGERPRINT = Digest::SHA256.hexdigest("a car history")
  OTHER = Digest::SHA256.hexdigest("an edited car history")

  setup { @token = register }

  test "a sealed report checks as unchanged, with its time" do
    seal = travel_to(Time.utc(2026, 12, 22, 17, 20)) { sealed }

    assert_equal({ "outcome" => "unchanged", "sealed_at" => "2026-12-22T17:20:00Z", "app_confirmed" => false }, check(FINGERPRINT, seal))
  end

  test "a seal still checks years later" do
    seal = sealed

    travel(5.years) { assert_equal "unchanged", check(FINGERPRINT, seal)["outcome"] }
  end

  test "an edited report checks as changed and gives no time" do
    assert_equal({ "outcome" => "changed" }, check(OTHER, sealed))
  end

  test "a seal made or altered by someone else is not known" do
    seal = sealed
    payload, signature = seal.split("--")
    another_purpose = ReportSeal.verifier.generate({ "sha256" => FINGERPRINT }, purpose: :other)
    altered = [ Base64.strict_encode64(Base64.decode64(payload).sub("false", "true")), signature ].join("--")

    [ altered, another_purpose, "", nil, 7, "x" * 5_000 ].each do |forged|
      assert_equal({ "outcome" => "unknown_seal" }, check(FINGERPRINT, forged), forged.inspect.first(40))
    end
  end

  test "a seal says when the install had passed the app check" do
    AppCheck.create!(install: Install.sole, platform: "android", outcome: :passed, reasons: [], evidence: {}, checked_at: Time.current)

    assert check(FINGERPRINT, sealed)["app_confirmed"]
  end

  test "an install that failed the app check gets a seal that says so" do
    AppCheck.create!(install: Install.sole, platform: "android", outcome: :failed, reasons: [ "app_not_recognized" ], evidence: {}, checked_at: Time.current)

    refute check(FINGERPRINT, sealed)["app_confirmed"]
  end

  test "only a phone with an install can seal" do
    post "/report_seals", params: { sha256: FINGERPRINT }, as: :json

    assert_response :unauthorized
  end

  test "a fingerprint that is not SHA-256 is refused on both sides" do
    [ nil, 5, "", FINGERPRINT.upcase, "#{FINGERPRINT}\n", FINGERPRINT.chop ].each do |bad|
      post "/report_seals", params: { sha256: bad }, headers: bearer(@token), as: :json
      assert_response :bad_request
      post "/report_checks", params: { sha256: bad, seal: "x" }, as: :json
      assert_response :bad_request
    end
  end

  test "an install seals at most 20 reports an hour" do
    20.times { sealed }
    post "/report_seals", params: { sha256: FINGERPRINT }, headers: bearer(@token), as: :json

    assert_response :too_many_requests
  end

  test "neither the fingerprint nor the seal reaches the log" do
    seal = nil
    log = capture_log do
      seal = sealed
      check(FINGERPRINT, seal)
    end

    assert_includes log, "/report_checks"
    refute_includes log, FINGERPRINT
    refute_includes log, seal
  end

  test "the check page needs no token" do
    get "/report"

    assert_response :ok
    assert_equal "text/html", response.media_type
    assert_includes response.body, "Check an Otto car history"
    assert_includes response.body, "The seal does not show that what the report says is true."
  end

  private

  def sealed
    post "/report_seals", params: { sha256: FINGERPRINT }, headers: bearer(@token), as: :json
    assert_response :created
    response.parsed_body.fetch("seal")
  end

  def check(fingerprint, seal)
    post "/report_checks", params: { sha256: fingerprint, seal: }, as: :json
    assert_response :ok
    response.parsed_body
  end
end
