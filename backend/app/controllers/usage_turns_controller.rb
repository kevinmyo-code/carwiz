class UsageTurnsController < ApplicationController
  STATUS = { counted: :created, repeated: :ok, recharged: :created, refused: :too_many_requests }.freeze

  rescue_from(TurnCap::OtherKind) { render json: { error: it.message }, status: :conflict }

  def create
    raise ActionController::BadRequest, "kind must be alert" unless request_body["kind"] == TurnCap::ALERT
    count = install.count_turn(turn_id, day: Date.current, cap: TurnCap.alert)
    render json: count.usage, status: STATUS.fetch(count.outcome)
  end

  private

  def turn_id
    id = request_body["turn_id"]
    raise ActionController::BadRequest, "turn_id is not a valid turn id" unless TurnId.valid?(id)
    id
  end
end
