module MonthlySpendCap
  DEFAULT = "300"

  def self.parse(value)
    cents = Integer(value)
    raise ArgumentError, "MONTHLY_SPEND_CAP_CENTS must be at least 1, got #{cents}" if cents < 1
    cents
  end
end
