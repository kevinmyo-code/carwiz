TurnCount = Data.define(:outcome, :used, :limit) do
  def self.decide(counted:, used:, limit:)
    return counted.repeatable? ? :repeated : :refused if counted
    used < limit ? :counted : :refused
  end
end
