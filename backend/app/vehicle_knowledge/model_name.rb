module ModelName
  def self.spaced(name) = name.to_s.upcase.squish

  def self.key(name) = name.to_s.upcase.gsub(/[^A-Z0-9]/, "")

  def self.words(name) = spaced(name).split(%r{[\s/]+})
end
