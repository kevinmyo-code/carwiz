class AppCheckMetrics
  TOP_REASONS = 5

  def initialize(people:, active:)
    @people = people
    @active = active
  end

  def to_h
    {
      platforms: AppCheckVerifiers.set_up,
      enforced_from: enforced_from&.iso8601,
      active_7d: standings,
      top_reasons_7d: top_reasons,
      registered_since_enforced:
    }
  end

  private

  attr_reader :people, :active

  def enforced_from = Rails.configuration.x.app_check_enforced_from

  def checks = AppCheck.where(install_id: active)

  def standings
    counts = AppCheck.outcomes.keys.index_with(0).merge(checks.group(:outcome).count)
    counts.merge("unchecked" => active.size - counts.values.sum)
  end

  def top_reasons
    phones = checks.pluck(:reasons).flatten.tally
    phones.sort_by { |reason, count| [ -count, reason ] }.first(TOP_REASONS).map { |reason, count| { reason:, phones: count } }
  end

  def registered_since_enforced
    return unless enforced_from
    registered = people.where(created_at: enforced_from.beginning_of_day..)
    { phones: registered.count, passed: registered.joins(:app_check).merge(AppCheck.passed).count }
  end
end
