TurnCount = Data.define(:outcome, :used, :limit) do
  def self.decide(counted:, used:, limit:)
    return :repeated if counted&.repeatable?
    return :refused if used >= limit
    counted ? :recharged : :counted
  end
end
