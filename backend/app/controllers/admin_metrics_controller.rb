class AdminMetricsController < ActionController::API
  include AdminOnly

  def show
    render json: BusinessMetrics.new.to_h
  end
end
