require "test_helper"

class JwksCacheTest < ActiveSupport::TestCase
  include IdentityTokens

  setup do
    @vendor = FakeVendor.new
    @cache = JwksCache.for(fake_providers(@vendor.url).fetch("google"))
  end

  teardown { @vendor.close }

  def serve(body = jwks, max_age: nil)
    @vendor.reply(200, body, max_age ? { "Cache-Control" => "public, max-age=#{max_age}, must-revalidate" } : {})
  end

  def fetches = @vendor.requests.size

  test "a listed key is fetched once and served from memory until its max-age" do
    serve(max_age: 3_600)

    assert_equal KEY.public_key.to_der, @cache.key(KID).to_der
    travel(59.minutes) { assert @cache.key(KID) }
    assert_equal 1, fetches
    assert_equal "/google/keys", @vendor.requests.pop.target
  end

  test "keys are fetched again once their max-age passes" do
    serve(max_age: 3_600)
    @cache.key(KID)
    serve(jwks([ "rotated", OTHER_KEY ]), max_age: 3_600)

    travel(61.minutes) { assert_equal OTHER_KEY.public_key.to_der, @cache.key("rotated").to_der }
    assert_equal 2, fetches
  end

  test "a max-age under five minutes is kept five minutes" do
    serve(max_age: 10)
    @cache.key(KID)

    travel(4.minutes) { @cache.key(KID) }
    assert_equal 1, fetches
  end

  test "a missing max-age is kept five minutes" do
    serve
    @cache.key(KID)

    travel(4.minutes) { @cache.key(KID) }
    assert_equal 1, fetches
    serve
    travel(6.minutes) { @cache.key(KID) }
    assert_equal 2, fetches
  end

  test "a max-age over a day is kept a day" do
    serve(max_age: 10 * 86_400)
    @cache.key(KID)
    serve

    travel(25.hours) { @cache.key(KID) }
    assert_equal 2, fetches
  end

  test "an unknown key id fetches the keys again at most once a minute" do
    serve(max_age: 3_600)
    @cache.key(KID)

    travel(2.minutes) do
      serve(jwks([ KID, KEY ], [ "rotated", OTHER_KEY ]), max_age: 3_600)
      assert @cache.key("rotated")
      assert_nil @cache.key("never-listed")
    end
    assert_equal 2, fetches
  end

  test "an unknown key id right after a fetch is not listed and fetches nothing" do
    serve(max_age: 3_600)

    assert_nil @cache.key("never-listed")
    assert_equal 1, fetches
  end

  test "a key server that answers an error is unavailable, and is not asked again for a minute" do
    @vendor.reply(500, "{}")

    assert_raises(JwksCache::Unavailable) { @cache.key(KID) }
    assert_raises(JwksCache::Unavailable) { @cache.key(KID) }
    assert_equal 1, fetches
    serve
    travel(61.seconds) { assert @cache.key(KID) }
  end

  test "a key server that does not answer is unavailable" do
    cache = JwksCache.for(fake_providers("http://127.0.0.1:9").fetch("apple"))

    assert_raises(JwksCache::Unavailable) { cache.key(KID) }
  end

  test "keys that are not readable, or hold no RS256 signing key, are unavailable" do
    [ "not json", { keys: "no" }.to_json, { keys: [ { kty: "EC", kid: KID } ] }.to_json,
      { keys: [ JWT::JWK.new(KEY.public_key, { kid: KID, use: "enc" }).export ] }.to_json,
      { keys: [ JWT::JWK.new(KEY.public_key, { kid: KID, alg: "RS512" }).export ] }.to_json ].each do |body|
      JwksCache::CACHES.clear
      serve(body)

      assert_raises(JwksCache::Unavailable, body) { JwksCache.for(fake_providers(@vendor.url).fetch("google")).key(KID) }
    end
  end
end
