module PushRegistrationForm
  TOKEN = /\A[\x21-\x7e]{1,4096}\z/
  PLATFORMS = %w[android ios].freeze
  TIME_ZONE_CHARS = 64
  APP_VERSION_CHARS = 32
  MAX_CARS = 10

  Invalid = Class.new(StandardError)

  module_function

  def parse(body)
    raise Invalid, "token must be 1 to 4096 printable characters with no spaces" unless body["token"].is_a?(String) && body["token"].match?(TOKEN)
    raise Invalid, "platform must be one of: #{PLATFORMS.join(", ")}" unless PLATFORMS.include?(body["platform"])
    raise Invalid, "time_zone must be an IANA time zone name, such as America/New_York" unless time_zone?(body["time_zone"])
    raise Invalid, "app_version must be 1 to #{APP_VERSION_CHARS} characters" unless app_version?(body["app_version"])
    raise Invalid, "recall_alerts must be true or false" unless [ true, false ].include?(body["recall_alerts"])
    [ body.slice("token", "platform", "time_zone", "app_version", "recall_alerts"), cars(body["cars"]) ]
  end

  def cars(value)
    raise Invalid, "cars must be a list of at most #{MAX_CARS} cars" unless value.is_a?(Array) && value.size <= MAX_CARS
    value.filter_map { watchable_car(it) }.uniq { |car| [ car[:make].downcase, car[:model].downcase, car[:model_year] ] }
  end

  def watchable_car(value)
    raise Invalid, "each car must be an object with make, model, and model_year" unless value.is_a?(Hash)
    { make: CarFields.name(value["make"], :make), model: CarFields.name(value["model"], :model), model_year: CarFields.model_year(value["model_year"]) }
  rescue CarFields::Invalid => error
    Rails.logger.info("push_registration car_skipped why=#{error.message.inspect}")
    nil
  end

  def time_zone?(value)
    value.is_a?(String) && value.length <= TIME_ZONE_CHARS && TZInfo::Timezone.get(value).present?
  rescue TZInfo::InvalidTimezoneIdentifier
    false
  end

  def app_version?(value) = value.is_a?(String) && value.length.between?(1, APP_VERSION_CHARS) && !value.include?("\0")
end
