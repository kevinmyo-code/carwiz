class VoiceTalksController < ApplicationController
  def create
    allowance = install.report_talk(call_id, seconds:, day: Date.current)
    render json: allowance.usage
  end

  private

  def call_id
    id = params.expect(:call_id)
    raise ActionController::BadRequest, "call_id is not a valid call id" unless TurnId.valid?(id)
    id
  end

  def seconds
    value = params.expect(:seconds)
    raise ActionController::BadRequest, "seconds must be a whole number from 0 to #{VoiceTalk::LONGEST_S}" unless value.is_a?(Integer) && value.between?(0, VoiceTalk::LONGEST_S)
    value
  end
end
