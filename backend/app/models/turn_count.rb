TurnCount = Data.define(:outcome, :used, :cap) do
  def self.decide(counted:, used:, limit:)
    return :repeated if counted&.repeatable?
    return :refused if used >= limit
    counted ? :recharged : :counted
  end

  def usage = cap.usage(used)
end
