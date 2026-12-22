module CarFields
  MAX_NAME_LENGTH = 64
  FIRST_MODEL_YEAR = 1950
  MODEL_YEARS_AHEAD = 2

  Invalid = Class.new(StandardError)

  module_function

  def name(value, field)
    spaced = value.squish if value.is_a?(String)
    raise Invalid, "#{field} must be 1 to #{MAX_NAME_LENGTH} characters" unless spaced&.length&.between?(1, MAX_NAME_LENGTH)
    spaced
  end

  def model_year(value)
    years = FIRST_MODEL_YEAR..(Date.current.year + MODEL_YEARS_AHEAD)
    year = Integer(value.to_s, 10, exception: false)
    raise Invalid, "model_year must be a year from #{years.first} to #{years.last}" unless years.cover?(year)
    year
  end
end
