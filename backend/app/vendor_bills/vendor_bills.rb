module VendorBills
  KEPT_FOR = { cartesia: 10.minutes, aws: 6.hours }.freeze
  READERS = { cartesia: -> { CartesiaCredits.configured }, aws: -> { AwsMonthCost.configured } }.freeze
  FAILURES = [ CartesiaCredits::Unreadable, AwsMonthCost::Unreadable ].freeze
  LINKED = {
    anthropic: { status: "not_set_up", spend_url: "https://platform.claude.com/spending/cost" },
    gemini: { status: "no_api", spend_url: "https://aistudio.google.com/spend" }
  }.freeze

  module_function

  def read(today: Date.current)
    READERS.to_h { |vendor, reader| [ vendor, bill(vendor, reader.call, today) ] }.merge(LINKED)
  end

  def bill(vendor, reader, today)
    return { status: "not_set_up" } unless reader
    Rails.cache.fetch([ "vendor_bill", vendor, today.iso8601 ], expires_in: KEPT_FOR.fetch(vendor)) do
      { status: "ok", checked_at: Time.current.utc.iso8601, **reader.month(today) }
    end
  rescue *FAILURES => e
    Rails.logger.warn("vendor_bill vendor=#{vendor} failed=#{e.message}")
    { status: "unavailable", error: e.message }
  end
end
