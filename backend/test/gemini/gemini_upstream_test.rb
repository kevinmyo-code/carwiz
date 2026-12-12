require "test_helper"

class GeminiUpstreamTest < ActiveSupport::TestCase
  test "a missing key stops the relay loudly instead of sending Gemini an empty key" do
    config = Rails.configuration.x
    kept = config.gemini_api_key
    [ nil, "" ].each do |key|
      config.gemini_api_key = key
      assert_raises(KeyError) { GeminiUpstream.from_config }
    end
  ensure
    config.gemini_api_key = kept
  end
end
