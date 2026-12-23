class AppCheckMetrics
  TOP_REASONS = 5

  def initialize(phones:, active:)
    @phones = phones
    @active = active
  end

  def to_h
    {
      platforms: AppCheckVerifiers.set_up,
      enforced_from: enforced_from&.iso8601,
      active_7d: standings,
      top_reasons_7d: top_reasons(checks_of(active)),
      registered_since_enforced:
    }
  end

  private

  attr_reader :phones, :active

  def enforced_from = Rails.configuration.x.app_check_enforced_from

  def checks_of(installs) = AppCheck.where(install_id: installs)

  def standings
    people = Install.people.where(id: active).ids
    counts = AppCheck.outcomes.keys.index_with(0).merge(checks_of(people).group(:outcome).count)
    counts.merge("unchecked" => people.size - counts.values.sum, "robots" => active.size - people.size)
  end

  def top_reasons(checks)
    phones = checks.pluck(:reasons).flatten.tally
    phones.sort_by { |reason, count| [ -count, reason ] }.first(TOP_REASONS).map { |reason, count| { reason:, phones: count } }
  end

  def registered_since_enforced
    return unless enforced_from
    registered = phones.where(created_at: enforced_from.beginning_of_day..)
    checks = checks_of(registered)
    { phones: registered.count, passed: checks.passed.count, top_reasons: top_reasons(checks) }
  end
end
