require "test_helper"

class TurnRecordTest < ActiveSupport::TestCase
  test "the database refuses a vin_hmac that is not a lowercase hex digest" do
    install, = Install.register
    [ "1HGCM82633A004352", "A" * 64, "a" * 63 ].each do |bad|
      assert_raises(ActiveRecord::CheckViolation, bad) do
        TurnRecord.transaction(requires_new: true) do
          TurnRecord.create!(install:, turn_id: "turn-1", user_text: "", otto_text: "", tool_calls: [], step_ms: {},
            model: "gemini-flash", prompt_version: "otto-1", vin_hmac: bad)
        end
      end
    end
  end
end
