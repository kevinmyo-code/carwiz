class AdminTesterRequestsController < ActionController::API
  include AdminRead

  FIELDS = %i[id asked_at name email phone car_make car_year reason].freeze

  def index
    response.set_header("Cache-Control", "no-store")
    render json: { tester_requests: TesterRequest.order(asked_at: :desc, id: :desc).map { it.slice(*FIELDS) } }
  end

  def destroy
    TesterRequest.where(id: params[:id]).delete_all
    head :no_content
  end
end
