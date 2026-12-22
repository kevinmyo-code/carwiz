require "test_helper"

class TesterRequestTest < ActiveSupport::TestCase
  include CapturedLog
  include Incompressible
  include SealSwitch

  EMAIL = "sam@example.com".freeze

  def keep(email: EMAIL, car_make: "Mazda")
    TesterRequest.keep({ name: "Sam Lee", email:, phone: "iPhone", car_make:, car_year: 2011, reason: nil })
  end

  def rows = TesterRequest.order(:id).map { [ it.email, it.car_make ] }

  [ true, false ].each do |on|
    position = "with the switch #{on ? "on" : "off"}"

    test "#{position}, a request that an older server took is found by its email and gets new answers" do
      OlderServer.takes_tester_request(car_make: "Honda")

      with_seal(on) { keep(car_make: "Mazda") }

      assert_equal [ [ EMAIL, "Mazda" ] ], rows
      assert_equal TesterRequest.digest(EMAIL), TesterRequest.sole.email_digest
    end

    test "#{position}, a request is found whether it was sealed or not" do
      [ true, false ].each do |earlier|
        TesterRequest.delete_all
        with_seal(earlier) { keep(car_make: "Mazda") }

        with_seal(on) { keep(car_make: "Kia") }

        assert_equal [ [ EMAIL, "Kia" ] ], rows
      end
    end

    test "#{position}, a row that an older server adds beside a sealed one is gone after the next request" do
      with_seal(true) { keep(car_make: "Mazda") }
      OlderServer.takes_tester_request(car_make: "Honda")
      assert_equal [ [ EMAIL, "Mazda" ], [ EMAIL, "Honda" ] ], rows

      with_seal(on) { keep(car_make: "Kia") }

      assert_equal [ [ EMAIL, "Kia" ] ], rows
    end
  end

  test "an older server finds a request that this one took with the switch off" do
    with_seal(false) { keep(car_make: "Mazda") }

    OlderServer.takes_tester_request(car_make: "Honda")

    assert_equal [ [ EMAIL, "Honda" ] ], rows
  end

  test "the longest name and email of the form fit when they are sealed" do
    name, local, domain = incompressible(80), incompressible(64), incompressible(185)
    email = "#{local}@#{domain}.com"
    answers = TesterRequestForm.parse({ "name" => name, "email" => email, "phone" => "Android", "make" => "Honda", "year" => "2009" })

    assert with_seal(true) { TesterRequest.keep(answers) }

    assert_equal [ [ name, email ] ], TesterRequest.all.map { [ it.name, it.email ] }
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
