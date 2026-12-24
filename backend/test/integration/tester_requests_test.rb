require "test_helper"

class TesterRequestsTest < ActionDispatch::IntegrationTest
  include CapturedLog

  KEY = "test-admin-key-0123456789abcdef".freeze

  setup do
    @kept_key = Rails.configuration.x.feedback_read_key
    Rails.configuration.x.feedback_read_key = KEY
  end

  teardown { Rails.configuration.x.feedback_read_key = @kept_key }

  def answers(**changed)
    { name: "Sam Lee", email: "Sam@Example.com", phone: "Android", make: "Honda", year: "2009", reason: "Mechanic", company: "" }.merge(changed)
  end

  def ask(body = answers, from: "198.51.100.23")
    post "/tester_requests", params: body.is_a?(String) ? body : body.to_json,
      headers: { "Content-Type" => "text/plain;charset=UTF-8", "Origin" => TesterRequestsController::SITE, "X-Forwarded-For" => from }
  end

  def admin(method, path = "/admin/tester_requests", key: KEY)
    public_send(method, path, headers: { "X-Otto-Admin-Key" => key }.compact)
  end

  test "a request from the website is saved, and the website may read the answer" do
    ask

    assert_response :created
    assert_equal({ "saved" => true }, response.parsed_body)
    assert_equal "https://otto.kevinwin.dev", response.headers["Access-Control-Allow-Origin"]
    row = TesterRequest.sole
    assert_equal [ "Sam Lee", "sam@example.com", "Android", "Honda", 2009, "Mechanic" ], [ row.name, row.email, row.phone, row.car_make, row.car_year, row.reason ]
  end

  test "the reason may be left out" do
    ask(answers(reason: ""))

    assert_response :created
    assert_nil TesterRequest.sole.reason
  end

  test "asking again with the same email keeps the first answers, and counts the later request" do
    ask
    ask(answers(email: "sam@example.com ", make: "Mazda"))

    assert_response :created
    assert_equal({ "saved" => true }, response.parsed_body)
    assert_equal [ "Honda", 1 ], TesterRequest.sole.then { [ it.car_make, it.asked_again ] }
  end

  test "answers that are missing, too long, or not valid are refused and store nothing" do
    [
      { name: " " }, { name: "a" * 81 }, { name: "Sam\nLee" }, { name: [ "Sam" ] }, { email: "sam" }, { email: "sam@example" }, { email: "sam@example.com,all@example.com" },
      { email: "a@#{"b" * 250}.com" }, { phone: "Windows" }, { make: "" }, { make: "a" * 41 }, { year: "09" }, { year: 2009 }, { year: "2009\n1" }, { reason: "Other" },
      { company: "Bots Inc" }, { admin: "yes" }
    ].each_with_index do |changed, index|
      ask(answers(**changed), from: "198.51.100.#{index}")
      assert_response :bad_request, changed.inspect
      assert_equal false, response.parsed_body["saved"]
      assert_equal TesterRequestsController::SITE, response.headers["Access-Control-Allow-Origin"]
    end
    ask("not json", from: "203.0.113.1")
    assert_response :bad_request
    ask(answers(name: "a" * 5_000), from: "203.0.113.2")
    assert_response :content_too_large
    assert_equal 0, TesterRequest.count
  end

  test "one address may ask 10 times an hour" do
    TesterRequestsController::REQUESTS_PER_HOUR.times { ask }
    ask
    assert_response :too_many_requests

    ask(from: "203.0.113.9")
    assert_response :created
  end

  test "a full list takes no new email, and still answers an email it holds" do
    TesterRequest.insert_all!(Array.new(TesterRequest::MOST) { { name: "Sam", email: "sam#{it}@example.com", email_digest: TesterRequest.digest("sam#{it}@example.com"), phone: "Android", car_make: "Honda", car_year: 2009, asked_at: Time.current } })

    ask
    assert_response :service_unavailable

    ask(answers(email: "sam7@example.com", make: "Mazda"))
    assert_response :created
    assert_equal TesterRequest::MOST, TesterRequest.count
  end

  test "no answer reaches the log" do
    log = capture_log do
      ask(answers(name: "Name Sentinel", email: "email-sentinel@example.com", make: "Make Sentinel"))
      ask(answers(name: "Name Sentinel", email: "email-sentinel"))
    end

    assert_includes log, "tester_request outcome=saved phone=Android status=201"
    assert_includes log, "tester_request outcome=refused"
    refute_match(/sentinel/i, log.lines.grep_v(/TesterRequest|SQL/).join)
  end

  test "the admin key reads the requests, newest first, and deletes one" do
    travel_to(2.days.ago) { ask }
    ask(answers(name: "Ana Ruiz", email: "ana@example.com", phone: "iPhone", reason: ""))

    admin(:get)
    assert_response :ok
    rows = response.parsed_body.fetch("tester_requests")
    assert_equal %w[ana@example.com sam@example.com], rows.map { it["email"] }
    assert_equal({ "name" => "Ana Ruiz", "phone" => "iPhone", "car_make" => "Honda", "car_year" => 2009, "reason" => nil, "asked_again" => 0 }, rows.first.slice("name", "phone", "car_make", "car_year", "reason", "asked_again"))

    admin(:delete, "/admin/tester_requests/#{rows.first["id"]}")
    assert_response :no_content
    assert_equal [ "sam@example.com" ], TesterRequest.pluck(:email)
  end

  test "without the admin key the requests are not found and none is deleted" do
    ask

    [ nil, "wrong" ].each do |key|
      admin(:get, key:)
      assert_response :not_found
      admin(:delete, "/admin/tester_requests/#{TesterRequest.sole.id}", key:)
      assert_response :not_found
    end
    assert_equal 1, TesterRequest.count
  end

  test "the daily expiry deletes a request after a year" do
    travel_to(366.days.ago) { ask(answers(email: "old@example.com")) }
    travel_to(364.days.ago) { ask }

    DailyExpiry.delete_expired("tester_request_expiry")

    assert_equal [ "sam@example.com" ], TesterRequest.pluck(:email)
  end
end
