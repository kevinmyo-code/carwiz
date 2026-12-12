class UsageTurnsController < ApplicationController
  STATUS = { counted: :created, repeated: :ok, refused: :too_many_requests }.freeze

  def create
    count = install.count_turn(
      params.require(:turn_id),
      day: Date.current,
      limit: Rails.configuration.x.daily_turn_limit
    )
    render json: { turns_today: count.used, daily_turn_limit: count.limit }, status: STATUS.fetch(count.outcome)
  end
end
