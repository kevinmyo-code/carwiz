ConsultSlot = Data.define(:outcome, :consult, :used, :limit) do
  def self.decide(saved:, running:, used:, limit:)
    return :reused if saved
    return :in_progress if running
    used >= limit ? :refused : :reserved
  end
end
