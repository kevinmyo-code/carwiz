require "test_helper"

class CarTransfersTest < ActionDispatch::IntegrationTest
  include CapturedLog

  SEALED = ("locked car " * 10).b
  CLAIM = "c" * 43

  setup do
    @seller = register
    @buyer = register
    @stranger = register
  end

  test "the buyer opens, takes, and confirms a car, and the server then holds no copy" do
    code = travel_to(Time.utc(2026, 12, 22, 18)) { offered }

    travel_to(Time.utc(2026, 12, 23, 18)) do
      assert_equal({ "sealed" => [ SEALED ].pack("m0"), "app_confirmed" => false, "sent_at" => "2026-12-22T18:00:00Z", "expires_at" => "2026-12-28T18:00:00Z" }, claim(:open, code))
      assert_equal "waiting", seen_by_seller(code)["state"]

      claim(:take, code)
      assert_equal "taken", seen_by_seller(code)["state"]
      claim(:received, code)
      assert_equal "received", seen_by_seller(code)["state"]
    end

    assert_nil CarTransfer.sole.sealed
  end

  test "a phone that stopped after it took the car can open and take it again until it confirms" do
    code = offered
    claim(:take, code)

    assert_equal [ SEALED ].pack("m0"), claim(:open, code)["sealed"]
    claim(:take, code)
    claim(:received, code)
    claim(:received, code)
    assert_response :no_content
    claim(:open, code)
    assert_response :conflict
  end

  test "only one phone gets the car" do
    code = offered
    claim(:take, code)

    %i[open take received].each do |step|
      claim(step, code, as: @stranger)
      assert_response :conflict, step.to_s
    end
    assert_equal SEALED, CarTransfer.sole.sealed
  end

  test "a seller cannot use up their own link, on this phone or on another one of their account" do
    code = offered
    user = User.create!(provider: "google", subject: "sam")
    [ @seller, @stranger ].each { |token| Install.authenticate(token).update!(user:) }

    [ @seller, @stranger ].product(%i[open take]).each do |token, step|
      claim(step, code, as: token)
      assert_response :forbidden, step.to_s
      assert_equal({ "error" => "own_transfer" }, response.parsed_body)
    end
    claim(:take, code)
    assert_response :no_content
  end

  test "a phone cannot confirm a car that it did not take" do
    code = offered

    claim(:received, code)

    assert_response :conflict
    assert_equal SEALED, CarTransfer.sole.sealed
  end

  test "the code without the claim from the link gives nothing" do
    code = offered

    claim(:open, code, claim: "d" * 43)
    assert_response :not_found
    [ nil, "", 7, "c" * 42, "c" * 43 + "\n" ].each do |bad|
      claim(:open, code, claim: bad)
      assert_response :bad_request, bad.inspect
    end
  end

  test "a cancelled car is gone at once" do
    code = offered

    delete "/car_transfers/#{code}", headers: bearer(@seller)

    assert_response :no_content
    assert_equal 0, CarTransfer.count
    claim(:open, code)
    assert_response :not_found
  end

  test "a car that a buyer took can no longer be cancelled" do
    code = offered
    claim(:take, code)

    delete "/car_transfers/#{code}", headers: bearer(@seller)

    assert_response :conflict
    assert_equal 1, CarTransfer.count
  end

  test "only the seller sees or cancels the transfer" do
    code = offered

    get "/car_transfers/#{code}", headers: bearer(@stranger)
    assert_response :not_found
    delete "/car_transfers/#{code}", headers: bearer(@stranger)
    assert_response :not_found
    assert_equal 1, CarTransfer.count
  end

  test "the link stops after 6 days, and the daily expiry deletes the copy within 7" do
    code = offered

    travel(6.days + 1.minute) do
      claim(:open, code)
      assert_response :not_found
      get "/car_transfers/#{code}", headers: bearer(@seller)
      assert_response :not_found
      DailyExpiry.delete_expired("car_transfer_expiry")
    end

    assert_equal 0, CarTransfer.count
  end

  test "the daily expiry keeps a car that still waits" do
    offered

    travel(6.days - 1.minute) { DailyExpiry.delete_expired("car_transfer_expiry") }

    assert_equal 1, CarTransfer.count
  end

  test "deleting the seller's install deletes the waiting car" do
    offered

    delete "/install", headers: bearer(@seller)

    assert_equal 0, CarTransfer.count
  end

  test "a seller holds at most 10 waiting cars" do
    10.times { offered }

    offer

    assert_response :too_many_requests
    assert_equal({ "error" => "too_many_open" }, response.parsed_body)
  end

  test "once all installs together offer 500 cars in a UTC day, a new one is refused until the next day, and a waiting car still reaches its buyer" do
    travel_to Time.utc(2026, 12, 14, 18)
    waiting = offered
    CarTransfer.insert_all(Array.new(499) { |n| { install_id: Install.authenticate(@stranger).id, code: "other-#{n}", claim_digest: "0" * 64, sealed: SEALED, app_confirmed: false, created_at: Time.current } })

    offer

    assert_response :too_many_requests
    assert_equal({ "error" => "all_installs_limit" }, response.parsed_body)
    assert_equal 500, CarTransfer.count
    claim(:take, waiting)
    assert_response :no_content

    travel_to Time.utc(2026, 12, 15, 0, 1)
    offered
  end

  test "once all installs together fill a UTC day's bytes with waiting cars, a new one is refused until a buyer has one of them" do
    stub_const(CarTransfer, :ALL_INSTALLS_DAILY_BYTES, 60.kilobytes) do
      code = offered(sealed: SecureRandom.random_bytes(60.kilobytes))

      offer(as: @stranger)
      assert_response :too_many_requests
      assert_equal({ "error" => "all_installs_limit" }, response.parsed_body)

      claim(:take, code)
      claim(:received, code)
      offer(as: @stranger)
      assert_response :created
    end
  end

  test "an offer that is not a sealed car is refused" do
    [ {}, { claim: CLAIM }, { claim: CLAIM, sealed: "not base64!" }, { claim: CLAIM, sealed: [ "x" * 28 ].pack("m0") }, { claim: "short", sealed: [ SEALED ].pack("m0") }, { claim: CLAIM, sealed: [ SEALED ].pack("m0"), vin: "1" } ].each do |body|
      post "/car_transfers", params: body, headers: bearer(@seller), as: :json
      assert_response :bad_request, body.inspect
    end
    assert_equal 0, CarTransfer.count
  end

  test "the buyer learns whether the seller's phone passed the app check" do
    AppCheck.create!(install: Install.authenticate(@seller), platform: "android", outcome: :passed, reasons: [], evidence: {}, checked_at: Time.current)

    assert claim(:open, offered)["app_confirmed"]
  end

  test "the log holds neither the claim nor the sealed car" do
    log = capture_log { claim(:open, offered) }

    assert_no_match CLAIM, log
    assert_no_match [ SEALED ].pack("m0"), log
  end

  test "the link's page opens for anyone and says nothing about the car or its code" do
    get "/car/#{offered}"

    assert_response :ok
    assert_equal "text/html", response.media_type
    page = response.body
    get "/car/unknown"
    assert_equal page, response.body
    assert_equal [ "no-referrer", "no-store" ], response.headers.values_at("Referrer-Policy", "Cache-Control")
  end

  private

  def offer(sealed: SEALED, as: @seller) = post("/car_transfers", params: { claim: CLAIM, sealed: [ sealed ].pack("m0") }, headers: bearer(as), as: :json)

  def offered(**)
    offer(**)
    assert_response :created
    response.parsed_body["code"]
  end

  def claim(step, code, as: @buyer, claim: CLAIM)
    post "/car_transfers/#{code}/#{step}", params: { claim: }, headers: bearer(as), as: :json
    response.parsed_body if response.media_type == "application/json"
  end

  def seen_by_seller(code)
    get "/car_transfers/#{code}", headers: bearer(@seller)
    response.parsed_body
  end
end
