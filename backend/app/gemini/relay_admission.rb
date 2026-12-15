class RelayAdmission
  Refusal = Data.define(:status, :body)

  def initialize(install, turn_id, kind)
    @install = install
    @turn_id = turn_id
    @cap = TurnCap.of(kind)
  end

  def refusal(leg) = send(leg)

  private

  def model
    return bad_turn unless TurnId.valid?(@turn_id)
    count_turn
  end

  def speech
    return bad_turn unless TurnId.valid?(@turn_id)
    return no_distil_speech if @cap.kind == TurnCap::DISTIL
    turn = @install.usage_turns.find_by(turn_id: @turn_id)
    return count_turn if turn.nil?
    return if turn.fresh?
    @install.still_kept!
    Refusal.new(:forbidden, { error: "speech belongs to a turn that was not counted in the last #{UsageTurn::FRESH_FOR.inspect}" })
  end

  def count_turn
    count = @install.count_turn(@turn_id, day: Date.current, cap: @cap)
    over_limit(count.usage) if count.outcome == :refused
  end

  def live
    @install.still_kept!
    voice = TurnCap.user
    used = @install.turns_on(Date.current)
    over_limit(voice.usage(used)) if used >= voice.limit
  end

  def warm_up = nil

  def bad_turn = Refusal.new(:bad_request, { error: "X-Otto-Turn is missing or not a valid turn id" })

  def no_distil_speech = Refusal.new(:bad_request, { error: "a distil has no speech" })

  def over_limit(body) = Refusal.new(:too_many_requests, body)
end
