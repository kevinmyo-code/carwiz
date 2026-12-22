require "test_helper"

class TesterRequestRaceTest < ActiveSupport::TestCase
  self.use_transactional_tests = false

  EMAIL = "sam@example.com".freeze

  teardown { TesterRequest.delete_all }

  def keep(car_make = "Mazda")
    TesterRequest.keep({ name: "Sam Lee", email: EMAIL, phone: "iPhone", car_make:, car_year: 2011, reason: nil })
  end

  def rows = TesterRequest.order(:id).map { [ it.email, it.car_make ] }

  def waiting? = ApplicationRecord.uncached { ApplicationRecord.connection.select_value("SELECT COUNT(*) FROM pg_locks WHERE NOT granted").positive? }

  def while_uncommitted(first, second)
    TesterRequest.transaction do
      first.call
      Thread.new { ApplicationRecord.connection_pool.with_connection { second.call } }.tap do |thread|
        deadline = 5.seconds.from_now
        sleep 0.01 until waiting? || Time.current > deadline
        assert waiting?, "the second request did not wait for the first"
        thread
      end
    end.value
  end

  test "two requests with one email at the same moment leave one row" do
    assert while_uncommitted(-> { keep("Honda") }, -> { keep("Kia") })

    assert_equal [ [ EMAIL, "Kia" ] ], rows
  end

  test "two requests at the same moment for an email that an older server took leave one row" do
    OlderServer.takes_tester_request(email: EMAIL)

    assert while_uncommitted(-> { keep("Honda") }, -> { keep("Kia") })

    assert_equal [ [ EMAIL, "Kia" ] ], rows
  end

  test "a request that arrives while an older server takes the same email leaves one row" do
    assert while_uncommitted(-> { OlderServer.takes_tester_request(email: EMAIL) }, -> { keep("Kia") })

    assert_equal [ [ EMAIL, "Kia" ] ], rows
  end
end
