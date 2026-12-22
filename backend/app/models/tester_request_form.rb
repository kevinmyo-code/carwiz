module TesterRequestForm
  BODY_BYTES = 4_000
  EMAIL_CHARS = 254
  RULES = {
    "name" => /\A[^[:cntrl:]]{1,80}\z/,
    "email" => /\A[^@[:space:][:cntrl:],;<>"]{1,64}@[^@[:space:][:cntrl:],;<>"]+\.[^@[:space:][:cntrl:],;<>".]+\z/,
    "phone" => /\A(Android|iPhone)\z/,
    "make" => /\A[^[:cntrl:]]{1,40}\z/,
    "year" => /\A(19|20)[0-9]{2}\z/,
    "reason" => /\A(Car owner|Mechanic|Recruiter)?\z/
  }.freeze
  TRAP = "company"

  Invalid = Class.new(StandardError)

  module_function

  def parse(body)
    raise Invalid, "the request has unknown fields" if (body.keys - RULES.keys - [ TRAP ]).any?
    raise Invalid, "#{TRAP} must be empty" if body[TRAP].present?
    answers = RULES.to_h { |field, rule| [ field, answer(field, body.fetch(field, ""), rule) ] }
    raise Invalid, "email is missing or not valid" if answers["email"].length > EMAIL_CHARS
    { name: answers["name"], email: answers["email"].downcase, phone: answers["phone"], car_make: answers["make"],
      car_year: Integer(answers["year"], 10), reason: answers["reason"].presence }
  end

  def answer(field, value, rule)
    text = value.is_a?(String) ? value.strip : ""
    raise Invalid, "#{field} is missing or not valid" unless text.match?(rule)
    text
  end
end
