UploadCount = Data.define(:outcome, :used, :limit) do
  def self.decide(repeated:, used:, limit:, all_installs_full: false)
    return :repeated if repeated
    return :refused if used >= limit
    all_installs_full ? :all_installs_refused : :stored
  end
end
