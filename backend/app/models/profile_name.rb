module ProfileName
  MAX_LENGTH = 80
  EDGE_SPACE = /\A[[:space:]]+|[[:space:]]+\z/
  NOT_ALLOWED = /[\p{Cc}\p{Zl}\p{Zp}\u202A-\u202E\u2066-\u2069]/

  Invalid = Class.new(StandardError)

  def self.parse(raw)
    raise Invalid, "name must be a string" unless raw.is_a?(String)
    name = raw.gsub(EDGE_SPACE, "")
    raise Invalid, "name must be 1 to #{MAX_LENGTH} characters" unless name.length.between?(1, MAX_LENGTH)
    raise Invalid, "name must not hold control characters or line breaks" if name.match?(NOT_ALLOWED)
    name
  end
end
