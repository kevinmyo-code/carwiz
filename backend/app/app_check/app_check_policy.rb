class AppCheckPolicy < Data.define(:install, :check, :enforced_from, :any_platform_set_up, :now)
  CHECK_AGAIN_AFTER = 1.hour

  def self.for(install, now: Time.current)
    new(install:, check: install.app_check, enforced_from: Rails.configuration.x.app_check_enforced_from, any_platform_set_up: AppCheckVerifiers.set_up.value?(true), now:)
  end

  def allowed? = passed? || !enforced?

  def offer? = any_platform_set_up && !passed? && (enforced? || check_due?)

  def offer = offer? ? { app_check: AppCheckChallenge.issue(install.id).offer } : {}

  private

  def passed? = check.present? && check.passed?

  def enforced? = any_platform_set_up && enforced_from.present? && enforced_from <= install.created_at.utc.to_date

  def check_due? = check.nil? || check.checked_at <= now - CHECK_AGAIN_AFTER
end
