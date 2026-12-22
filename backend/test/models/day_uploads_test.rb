require "test_helper"

class DayUploadsTest < ActiveSupport::TestCase
  DISK = 20.gigabytes

  test "full days of calls and logs, each kept for its whole time, fit on the database's disk with a quarter to spare" do
    kept = [ CallTranscript, DiagnosticLog ].sum { it::ALL_INSTALLS_DAILY_BYTES * it::KEPT_FOR.in_days }

    assert_operator kept, :<=, DISK * 3 / 4
  end
end
