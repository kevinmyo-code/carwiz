ConsultSlot = Data.define(:outcome, :consult, :used, :limit) do
  def self.decide(saved:, used:, limit:)
    return :reused if saved
    used >= limit ? :refused : :reserved
  end
end
