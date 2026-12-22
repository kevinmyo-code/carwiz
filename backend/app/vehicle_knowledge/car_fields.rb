module CarFields
  MAX_NAME_LENGTH = 64
  FIRST_MODEL_YEAR = 1950
  MODEL_YEARS_AHEAD = 2
  FOUR_DIGITS = /\A\d{4}\z/

  Invalid = Class.new(StandardError)

  module_function

  def name(value, field)
    spaced = value.squish if CallTranscriptForm.text?(value, MAX_NAME_LENGTH)
    raise Invalid, "#{field} must be 1 to #{MAX_NAME_LENGTH} characters" if spaced.blank?
    spaced
  end

  def model_year(value)
    years = FIRST_MODEL_YEAR..(Date.current.year + MODEL_YEARS_AHEAD)
    year = value.is_a?(String) && value.match?(FOUR_DIGITS) ? value.to_i : value
    raise Invalid, "model_year must be a year from #{years.first} to #{years.last}" unless year.is_a?(Integer) && years.cover?(year)
    year
  end
end
