class CarBuildOutcome < Data.define(:build_id, :state, :reason, :seconds)
  FIELDS = %w[build_id reason seconds state].freeze
  REASON = /\A[a-z_]{1,40}\z/
  SECONDS = 0..86_400
  FRESH_FOR = 5.minutes

  Invalid = Class.new(StandardError)
  Unsigned = Class.new(StandardError)

  class << self
    def verify!(target, body:, sent_at:, signature:, now: Time.current)
      raise Unsigned unless target && sent_at.to_s.match?(/\A\d{1,12}\z/)
      raise Unsigned unless target.signed?(signature, "outcome", sent_at, body) && (now.to_i - sent_at.to_i).abs <= FRESH_FOR
    end

    def parse(body)
      raise Invalid, "an outcome holds exactly #{FIELDS.join(", ")}" unless body.keys.sort == FIELDS
      build_id, reason, seconds, state = body.values_at(*FIELDS)
      raise Invalid, "build_id is not valid" unless CarBuild.id?(build_id)
      raise Invalid, "seconds is not valid" unless seconds.is_a?(Integer) && SECONDS.cover?(seconds)
      raise Invalid, "a ready car has no reason, and a failed one names it" unless told?(state, reason)
      new(build_id:, state:, reason:, seconds:)
    end

    private

    def told?(state, reason)
      case state
      when "ready" then reason.nil?
      when "failed" then reason.is_a?(String) && reason.match?(REASON)
      end
    end
  end
end
