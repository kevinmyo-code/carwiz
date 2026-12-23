require "test_helper"

class DataReadTest < ActiveSupport::TestCase
  test "reads of one dataset in the same hour add up in one row, and the next hour starts a new one" do
    DataRead.record("feedbacks", rows: 3, at: Time.utc(2026, 12, 19, 15, 40))
    DataRead.record("feedbacks", rows: 0, at: Time.utc(2026, 12, 19, 15, 5))
    DataRead.record("call_transcripts", rows: 1, at: Time.utc(2026, 12, 19, 15, 50))
    DataRead.record("feedbacks", rows: 7, at: Time.utc(2026, 12, 19, 16))

    assert_equal [
      [ "call_transcripts", Time.utc(2026, 12, 19, 15), 1, 1, Time.utc(2026, 12, 19, 15, 50) ],
      [ "feedbacks", Time.utc(2026, 12, 19, 15), 2, 3, Time.utc(2026, 12, 19, 15, 40) ],
      [ "feedbacks", Time.utc(2026, 12, 19, 16), 1, 7, Time.utc(2026, 12, 19, 16) ]
    ], DataRead.order(:dataset, :hour).pluck(:dataset, :hour, :reads, :rows, :last_at)
  end

  test "lately adds up each dataset over 30 days, the most recently opened first" do
    DataRead.record("feedbacks", rows: 900, at: Time.utc(2026, 11, 19, 23, 59))
    DataRead.record("feedbacks", rows: 4, at: Time.utc(2026, 11, 20))
    DataRead.record("feedbacks", rows: 5, at: Time.utc(2026, 12, 1, 9))
    DataRead.record("tester_requests", rows: 2, at: Time.utc(2026, 12, 19, 14, 30))

    assert_equal [
      { dataset: "tester_requests", reads: 1, rows: 2, last_at: "2026-12-19T14:30:00Z" },
      { dataset: "feedbacks", reads: 2, rows: 9, last_at: "2026-12-01T09:00:00Z" }
    ], DataRead.lately(Date.new(2026, 12, 19))
  end
end
