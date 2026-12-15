class UsageTurnsController < ApplicationController
  STATUS = { counted: :created, repeated: :ok, recharged: :created, refused: :too_many_requests }.freeze

  def create
    count = install.count_turn(turn_id, day: Date.current, cap: TurnCap.user)
    render json: count.usage, status: STATUS.fetch(count.outcome)
  end

  private

  def turn_id
    id = params.expect(:turn_id)
    raise ActionController::BadRequest, "turn_id is not a valid turn id" unless TurnId.valid?(id)
    id
  end
end
