class AdminMetricsController < ActionController::API
  include AdminRead

  def show
    render json: BusinessMetrics.new.to_h
  end
end
