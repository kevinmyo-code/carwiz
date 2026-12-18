require "test_helper"

class BedrockShortTermKeyTest < ActiveSupport::TestCase
  KEY = BedrockShortTermKey.new(access_key_id: "AKIDEXAMPLE", secret_access_key: "wJalrXUtnFEMI/K7MDENG+bPxRfiCYEXAMPLEKEY", region: "us-east-2")

  test "a key matches the one aws-bedrock-token-generator 1.1.0 makes from the same credentials and clock" do
    presigned = "bedrock.amazonaws.com/?Action=CallWithBearerToken&X-Amz-Algorithm=AWS4-HMAC-SHA256" \
      "&X-Amz-Credential=AKIDEXAMPLE%2F20261218%2Fus-east-2%2Fbedrock%2Faws4_request&X-Amz-Date=20261218T120000Z" \
      "&X-Amz-Expires=3600&X-Amz-SignedHeaders=host" \
      "&X-Amz-Signature=26a2ef7ded6cd1aae14c139704fd78954f2f38133f820806ba5272b7b4fd82cd&Version=1"

    assert_equal "bedrock-api-key-#{Base64.strict_encode64(presigned)}", KEY.mint(valid_for: 1.hour, at: Time.utc(2026, 12, 18, 12))
  end

  test "a key lasts as long as it is asked to" do
    presigned = Base64.strict_decode64(KEY.mint(valid_for: 15.minutes, at: Time.utc(2026, 12, 18, 12)).delete_prefix("bedrock-api-key-"))

    assert_includes presigned, "&X-Amz-Expires=900&"
  end
end
