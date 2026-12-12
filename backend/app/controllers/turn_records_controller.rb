class TurnRecordsController < ApplicationController
  rescue_from TurnRecordBatch::Invalid do |error|
    render json: { error: error.message }, status: :bad_request
  end

  def create
    records = TurnRecordBatch.parse(request.request_parameters["records"], vin_key: Rails.configuration.x.vin_hash_key)
    stored = install.store_turn_records(records)
    render json: { stored:, repeated: records.size - stored }, status: :created
  end
end
