require "test_helper"

class AppVersionsTableTest < ActiveSupport::TestCase
  test "an empty variable reads as unset" do
    assert_nil AppVersions.table("ANDROID_MINIMUM_BUILD" => "")["android"].minimum_build
  end

  test "a build that is not a whole number of at least 1 is refused by name" do
    %w[0 -4 0.1.312 v312].each do |value|
      error = assert_raises(ArgumentError) { AppVersions.table("ANDROID_MINIMUM_BUILD" => value) }
      assert_match "ANDROID_MINIMUM_BUILD", error.message
    end
  end

  test "an iPhone build with no store page to open is refused" do
    %w[IOS_MINIMUM_BUILD IOS_RECOMMENDED_BUILD].each do |name|
      error = assert_raises(ArgumentError) { AppVersions.table(name => "7") }
      assert_match "IOS_STORE_URL", error.message
    end
  end

  test "a store page outside Apple's stores is refused" do
    [ "http://apps.apple.com/app/id1", "https://apps.apple.com.example.com/app/id1", "https://example.com" ].each do |url|
      error = assert_raises(ArgumentError) { AppVersions.table("IOS_STORE_URL" => url) }
      assert_match "IOS_STORE_URL", error.message
    end
  end
end
