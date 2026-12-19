class CartesiaCredits
  PATH = "/usage/credits"
  VERSION = "2026-03-01"
  CENTS_PER_CREDIT = 0.005

  Unreadable = Class.new(StandardError)

  def self.configured(config = Rails.configuration.x)
    config.cartesia_admin_api_key&.then { new(it, url: config.cartesia_url) }
  end

  def initialize(admin_key, url:)
    @admin_key = admin_key
    @url = url
  end

  def month(today)
    days = credits_by_day(today.beginning_of_month, today + 1)
    credits = days.sum { it[:credits] }
    { credits:, cents: (credits * CENTS_PER_CREDIT).round, days: }
  end

  private

  def credits_by_day(from, to)
    query = URI.encode_www_form(start_ts: "#{from.iso8601}T00:00:00Z", end_ts: "#{to.iso8601}T00:00:00Z", interval: "day")
    status, body = VendorHttp.get(URI("#{@url}#{PATH}?#{query}"), { "Authorization" => "Bearer #{@admin_key}", "Cartesia-Version" => VERSION })
    raise Unreadable, "cartesia answered #{status}" unless status == 200
    JSON.parse(body).fetch("data").map { { day: it.fetch("start_ts").first(10), credits: Integer(it.fetch("credits")) } }
  rescue JSON::ParserError, KeyError, TypeError, ArgumentError, NoMethodError
    raise Unreadable, "cartesia answered with usage that is not readable"
  rescue VendorHttp::Down => e
    raise Unreadable, "cartesia did not answer: #{e.message}"
  end
end
