class RelayAdmission
  Refusal = Data.define(:status, :body)

  def initialize(install, turn_id)
    @install = install
    @turn_id = turn_id
    @limit = Rails.configuration.x.daily_turn_limit
  end

  def refusal(leg) = send(leg)

  private

  def model
    return bad_turn unless TurnId.valid?(@turn_id)
    count = @install.count_turn(@turn_id, day: Date.current, limit: @limit)
    over_limit(count.used) if count.outcome == :refused
  end

  def speech
    return bad_turn unless TurnId.valid?(@turn_id)
    return if @install.usage_turns.fresh.exists?(turn_id: @turn_id)
    @install.still_kept!
    Refusal.new(:forbidden, { error: "speech belongs to a turn that was not counted in the last #{UsageTurn::FRESH_FOR.inspect}" })
  end

  def live
    @install.still_kept!
    used = @install.turns_on(Date.current)
    over_limit(used) if used >= @limit
  end

  def warm_up = nil

  def bad_turn = Refusal.new(:bad_request, { error: "X-Otto-Turn is missing or not a valid turn id" })

  def over_limit(used) = Refusal.new(:too_many_requests, { turns_today: used, daily_turn_limit: @limit })
end
