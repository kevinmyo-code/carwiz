class BusinessMetrics
  DAYS = 30
  TOP_SPENDERS = 10

  def initialize(today: Date.current)
    @today = today
    @days = (today - (DAYS - 1))..today
  end

  def to_h
    {
      generated_at: Time.current.utc.iso8601,
      users:,
      month:,
      days: daily,
      top_spenders:,
      diagnoses: scoreboard.to_h,
      repair_data: RepairDataSummary.new.to_h,
      signals:,
      caps:,
      money:,
      app_check: AppCheckMetrics.new(phones: Install.phone, active: active_on((today - 6)..today, Install.phone)).to_h,
      data_reads: DataRead.lately(today)
    }
  end

  def scoreboard = DiagnosisScoreboard.new(today:)

  private

  attr_reader :today, :days

  def users
    {
      total: people.count,
      robots: Install.robots.count,
      new_today: new_since(today),
      new_7d: new_since(today - 6),
      new_30d: new_since(days.first),
      active_today: active_on(today..today).size,
      active_7d: active_on((today - 6)..today).size,
      active_30d: active_on(days).size,
      estimated_cents_30d: SpendRates.cents(talk_s: of_people(VoiceTalk).where(day: days).sum(:seconds), consults: of_people(Consult).where(day: days).count),
      returning_7d: returning_7d
    }
  end

  def month
    range = today.all_month
    talk_s = of_people(VoiceTalk).where(day: range).sum(:seconds)
    consults = of_people(Consult).where(day: range).count
    {
      starts_on: range.first.iso8601,
      calls: of_people(VoiceTalk).where(day: range).distinct.count(Arel.sql("(install_id, call_id)")),
      talk_minutes: (talk_s / 60.0).round(1),
      consults:,
      estimated_cents: SpendRates.cents(talk_s:, consults:),
      installs_at_spend_cap: spend_by_install(range).count { |_, cents| cents >= cap_cents }
    }
  end

  def daily
    talk = of_people(VoiceTalk).where(day: days).group(:day).pluck(:day, Arel.sql("count(*)"), Arel.sql("sum(seconds)")).to_h { |day, calls, seconds| [ day, [ calls, seconds ] ] }
    consults = of_people(Consult).where(day: days).group(:day).count
    installs = people.where(created_at: days.first.beginning_of_day..).group(Arel.sql("(created_at at time zone 'UTC')::date")).count
    active = active_by_day
    days.map do |day|
      calls, talk_s = talk.fetch(day, [ 0, 0 ])
      {
        day: day.iso8601,
        new_installs: installs.fetch(day, 0),
        active_installs: active.fetch(day, 0),
        calls:,
        talk_minutes: (talk_s / 60.0).round(1),
        consults: consults.fetch(day, 0),
        estimated_cents: SpendRates.cents(talk_s:, consults: consults.fetch(day, 0))
      }
    end
  end

  def top_spenders
    range = today.all_month
    spend = spend_by_install(range)
    talk = of_people(VoiceTalk).where(day: range).group(:install_id).sum(:seconds)
    consults = of_people(Consult).where(day: range).group(:install_id).count
    spend.max_by(TOP_SPENDERS) { |_, cents| cents }.map do |install_id, cents|
      { install: install_id.first(8), estimated_cents: cents, talk_minutes: (talk.fetch(install_id, 0) / 60.0).round(1), consults: consults.fetch(install_id, 0) }
    end
  end

  def caps
    {
      daily_talk_minutes: Rails.configuration.x.daily_talk_minutes,
      monthly_spend_cap_cents: cap_cents,
      daily_consult_limit: Consult::DAILY_LIMIT,
      talk_cents_per_minute: SpendRates::TALK_CENTS_PER_MINUTE,
      consult_cents: SpendRates::CONSULT_CENTS,
      installs_at_talk_cap_today: of_people(VoiceTalk).where(day: today).group(:install_id).having("sum(seconds) >= ?", Rails.configuration.x.daily_talk_minutes * 60).count.size
    }
  end

  def signals
    {
      feedback_7d: of_people(Feedback).where(created_at: (today - 6).beginning_of_day..).group(:kind).count,
      diagnostic_logs_today: of_people(DiagnosticLog).uploaded_on(today).count
    }
  end

  def money
    range = today.all_month
    cost_cents = SpendRates.cents(talk_s: VoiceTalk.where(day: range).sum(:seconds), consults: Consult.where(day: range).count)
    revenue_cents = 0
    { charging: false, revenue_cents:, estimated_cost_cents: cost_cents, estimated_profit_cents: revenue_cents - cost_cents }
  end

  def cap_cents = Rails.configuration.x.monthly_spend_cap_cents

  def people = Install.people

  def of_people(usage) = usage.where(install_id: people.select(:id))

  def spend_by_install(range)
    talk = of_people(VoiceTalk).where(day: range).group(:install_id).sum(:seconds)
    consults = of_people(Consult).where(day: range).group(:install_id).count
    (talk.keys | consults.keys).to_h { |id| [ id, SpendRates.cents(talk_s: talk.fetch(id, 0), consults: consults.fetch(id, 0)) ] }
  end

  def new_since(day) = people.where(created_at: day.beginning_of_day..).count

  def active_on(range, installs = people)
    used = { day: range, install_id: installs.select(:id) }
    UsageTurn.where(used).distinct.pluck(:install_id) | VoiceTalk.where(used).distinct.pluck(:install_id)
  end

  def active_by_day
    pairs = of_people(UsageTurn).where(day: days).distinct.pluck(:day, :install_id) | of_people(VoiceTalk).where(day: days).distinct.pluck(:day, :install_id)
    pairs.group_by(&:first).transform_values(&:size)
  end

  def returning_7d
    older = people.where(created_at: ...(today - 6).beginning_of_day).pluck(:id)
    (active_on((today - 6)..today) & older).size
  end
end
