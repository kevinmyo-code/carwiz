module SpendRates
  TALK_CENTS_PER_MINUTE = 3.1
  CONSULT_CENTS = 10

  def self.cents(talk_s:, consults:) = (talk_s * TALK_CENTS_PER_MINUTE / 60 + consults * CONSULT_CENTS).round
end
