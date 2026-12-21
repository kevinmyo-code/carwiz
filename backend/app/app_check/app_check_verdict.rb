AppCheckVerdict = Data.define(:outcome, :reasons, :evidence) do
  def self.judged(reasons, evidence = {}) = new(outcome: reasons.empty? ? :passed : :failed, reasons:, evidence:)

  def self.undecided(reason) = new(outcome: :undecided, reasons: [ reason ], evidence: {})
end
