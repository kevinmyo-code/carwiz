TranscriptCount = Data.define(:outcome, :used, :limit) do
  def self.decide(repeated:, used:, limit:)
    return :repeated if repeated
    used >= limit ? :refused : :stored
  end
end
