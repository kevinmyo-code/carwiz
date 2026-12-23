require "test_helper"

class DayUploadsTest < ActiveSupport::TestCase
  DISK = 20.gigabytes
  KEPT_FOR = {
    CallTranscript => CallTranscript::KEPT_FOR,
    DiagnosticLog => DiagnosticLog::KEPT_FOR,
    Feedback => Feedback::KEPT_FOR,
    CarTransfer => CarTransfer::OPEN_FOR + DailyExpiry::EVERY
  }.freeze

  test "full days of each kind of upload, each kept for its whole time, fit on the database's disk with a quarter to spare" do
    kept = KEPT_FOR.sum { |uploads, time| uploads::ALL_INSTALLS_DAILY_BYTES * time.in_days }

    assert_operator kept, :<=, DISK * 3 / 4
  end
end
