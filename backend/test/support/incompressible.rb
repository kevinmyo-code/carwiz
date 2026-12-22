module Incompressible
  CHARACTERS = (0x4E00..0x9FFF).to_a.freeze

  def incompressible(length) = Array.new(length) { CHARACTERS.sample }.pack("U*")
end
