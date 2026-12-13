ModelMatch = Data.define(:kind, :nhtsa_models) do
  def self.none = new(kind: :none, nhtsa_models: [])

  def none? = kind == :none
end
