require "test_helper"

class AppVersionsTest < ActionDispatch::IntegrationTest
  setup { @kept = Rails.configuration.x.app_versions }

  teardown { Rails.configuration.x.app_versions = @kept }

  test "a deploy with no builds set asks nobody to update" do
    ask_for({})

    %w[android ios].each do |platform|
      assert_equal({ "minimum_build" => nil, "recommended_build" => nil, "store_url" => nil }, versions(platform))
    end
  end

  test "each phone reads its own builds with no install token" do
    ask_for(
      "ANDROID_MINIMUM_BUILD" => "300",
      "ANDROID_RECOMMENDED_BUILD" => "312",
      "IOS_MINIMUM_BUILD" => "7",
      "IOS_STORE_URL" => "https://testflight.apple.com/join/otto"
    )

    assert_equal({ "minimum_build" => 300, "recommended_build" => 312, "store_url" => nil }, versions("android"))
    assert_equal({ "minimum_build" => 7, "recommended_build" => nil, "store_url" => "https://testflight.apple.com/join/otto" }, versions("ios"))
  end

  test "another platform is not found" do
    get "/app_versions/windows"

    assert_response :not_found
  end

  private

  def ask_for(env)
    Rails.configuration.x.app_versions = AppVersions.table(env)
  end

  def versions(platform)
    get "/app_versions/#{platform}"
    assert_response :ok
    response.parsed_body
  end
end
