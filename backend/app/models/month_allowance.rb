MonthAllowance = Data.define(:spent_cents, :cap_cents, :month) do
  def self.of(install, day:)
    month = day.all_month
    spent_cents = SpendRates.cents(talk_s: install.voice_talks.where(day: month).sum(:seconds), consults: install.consults.where(day: month).count)
    new(spent_cents:, cap_cents: Rails.configuration.x.monthly_spend_cap_cents, month: month.first)
  end

  def used_up? = spent_cents >= cap_cents

  def resets_at = month.next_month.in_time_zone("UTC").iso8601

  def usage = { spend_cents_this_month: spent_cents, monthly_spend_cap_cents: cap_cents }
end
