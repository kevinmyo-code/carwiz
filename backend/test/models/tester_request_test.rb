require "test_helper"

class TesterRequestTest < ActiveSupport::TestCase
  include CapturedLog

  EMAIL = "sam@example.com".freeze

  def keep(email: EMAIL, car_make: "Mazda")
    TesterRequest.keep({ name: "Sam Lee", email:, phone: "iPhone", car_make:, car_year: 2011, reason: nil })
  end

  def rows = TesterRequest.order(:id).map { [ it.email, it.car_make ] }

  test "a request that an older server took is found by its email and gets new answers" do
    OlderServer.takes_tester_request(car_make: "Honda")

    keep(car_make: "Mazda")

    assert_equal [ [ EMAIL, "Mazda" ] ], rows
    assert_equal TesterRequest.digest(EMAIL), TesterRequest.sole.email_digest
  end

  test "an older server finds a request that this one took" do
    keep(car_make: "Mazda")
    OlderServer.takes_tester_request(car_make: "Honda")
    assert_equal [ [ EMAIL, "Honda" ] ], rows

    keep(car_make: "Kia")
    assert_equal [ [ EMAIL, "Kia" ] ], rows
  end

  test "requests of other people stay as they are" do
    OlderServer.takes_tester_request(email: "ana@example.com", car_make: "Honda")

    keep

    assert_equal [ [ "ana@example.com", "Honda" ], [ EMAIL, "Mazda" ] ], rows
  end

  test "the limit counts the requests that have no digest" do
    TesterRequest.insert_all!(Array.new(TesterRequest::MOST - 1) { { name: "Sam", email: "sam#{it}@example.com", phone: "Android", car_make: "Honda", car_year: 2009, asked_at: Time.current } })
    OlderServer.takes_tester_request(email: "ana@example.com")

    refute keep
    assert keep(email: "ana@example.com")
    assert_equal TesterRequest::MOST, TesterRequest.count
  end

  test "the lookup by plain email logs no email" do
    OlderServer.takes_tester_request

    log = capture_log { TesterRequest.send(:give_digest, EMAIL, TesterRequest.digest(EMAIL)) }

    assert_includes log, "UPDATE"
    refute_includes log, EMAIL
  end
end
