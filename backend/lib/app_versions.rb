AppVersions = Data.define(:minimum_build, :recommended_build, :store_url) do
  def self.table(env)
    {
      "android" => new(minimum_build: build(env, "ANDROID_MINIMUM_BUILD"), recommended_build: build(env, "ANDROID_RECOMMENDED_BUILD"), store_url: nil),
      "ios" => iphone(env)
    }.freeze
  end

  def self.iphone(env)
    versions = new(minimum_build: build(env, "IOS_MINIMUM_BUILD"), recommended_build: build(env, "IOS_RECOMMENDED_BUILD"), store_url: store_url(env["IOS_STORE_URL"]))
    asks_for_an_update = versions.minimum_build || versions.recommended_build
    raise ArgumentError, "IOS_MINIMUM_BUILD and IOS_RECOMMENDED_BUILD need IOS_STORE_URL, the page the iPhone app opens to update" if asks_for_an_update && versions.store_url.nil?
    versions
  end

  def self.build(env, name)
    value = env[name].presence
    return nil if value.nil?
    number = Integer(value, 10, exception: false)
    raise ArgumentError, "#{name} must be a whole number of at least 1, got #{value}" if number.nil? || number < 1
    number
  end

  def self.store_url(value)
    url = value.presence
    return nil if url.nil?
    raise ArgumentError, "IOS_STORE_URL must start with one of #{self::IPHONE_STORES.join(" or ")}, got #{url}" unless url.start_with?(*self::IPHONE_STORES)
    url
  end
end

AppVersions::IPHONE_STORES = %w[https://apps.apple.com/ https://testflight.apple.com/].freeze
