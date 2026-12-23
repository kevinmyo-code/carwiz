require "test_helper"

class CarBuilderTargetTest < ActiveSupport::TestCase
  test "the builder is off when neither value is set" do
    assert_nil CarBuilderTarget.parse(nil, "")
  end

  test "half a setup or a bad value stops the boot" do
    [ [ "https://builder.example", nil ], [ nil, "ab" * 32 ], [ "http://builder.example", "ab" * 32 ], [ "https://builder.example/", "ab" * 32 ], [ "https://builder.example", "ab" ] ].each do |url, secret|
      assert_raises(ArgumentError, "#{url} #{secret}") { CarBuilderTarget.parse(url, secret) }
    end
  end
end
