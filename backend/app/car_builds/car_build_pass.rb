class CarBuildPass < Data.define(:purpose, :build_id, :expires_at)
  VALID_FOR = { photos: 2.hours, car: 1.hour }.freeze

  def self.issue(purpose, build_id, now: Time.current) = new(purpose:, build_id:, expires_at: now + VALID_FOR.fetch(purpose))

  def offer(target) = { url: "#{target.url}/builds/#{build_id}", pass: token(target), expires_at: expires_at.utc.iso8601 }

  private

  def token(target)
    until_s = expires_at.to_i
    "#{until_s}.#{target.sign("pass", purpose, build_id, until_s)}"
  end
end
