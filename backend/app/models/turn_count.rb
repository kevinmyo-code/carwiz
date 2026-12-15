TurnCount = Data.define(:outcome, :used, :cap) do
  def self.decide(counted:, used:, limit:)
    return :repeated if counted&.repeatable?
    return :refused if used >= limit
    counted ? :recharged : :counted
  end

  def limit = cap.limit

  def over_limit = cap.over_limit(used)
end
