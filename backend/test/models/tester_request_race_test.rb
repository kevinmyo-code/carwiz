require "test_helper"

class TesterRequestRaceTest < ActiveSupport::TestCase
  include LockRace
  include SealSwitch

  self.use_transactional_tests = false

  EMAIL = "sam@example.com".freeze

  teardown { TesterRequest.delete_all }

  def keep(car_make = "Mazda")
    TesterRequest.keep({ name: "Sam Lee", email: EMAIL, phone: "iPhone", car_make:, car_year: 2011, reason: nil })
  end

  def rows = TesterRequest.order(:id).map { [ it.email, it.car_make, it.asked_again ] }

  [ true, false ].each do |on|
    position = "with the switch #{on ? "on" : "off"}"

    test "#{position}, two requests with one email at the same moment leave the first one" do
      with_seal(on) { assert while_uncommitted(-> { keep("Honda") }, -> { keep("Kia") }) }

      assert_equal [ [ EMAIL, "Honda", 1 ] ], rows
    end

    test "#{position}, two requests at the same moment for an email that an older server took leave the first one" do
      OlderServer.takes_tester_request(email: EMAIL)

      with_seal(on) { assert while_uncommitted(-> { keep("Honda") }, -> { keep("Kia") }) }

      assert_equal [ [ EMAIL, "Honda", 2 ] ], rows
    end
  end

  test "a request that arrives while an older server takes the same email leaves the first one" do
    with_seal(false) { assert while_uncommitted(-> { OlderServer.takes_tester_request(email: EMAIL) }, -> { keep("Kia") }) }

    assert_equal [ [ EMAIL, "Honda", 1 ] ], rows
  end
end
