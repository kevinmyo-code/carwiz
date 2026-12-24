class AdminTesterRequestsController < ActionController::API
  include AdminRead

  FIELDS = %i[id asked_at name email phone car_make car_year reason asked_again].freeze

  def index
    requests = TesterRequest.order(asked_at: :desc, id: :desc).to_a
    opened(TesterRequest.table_name, rows: requests.size)
    response.set_header("Cache-Control", "no-store")
    render json: { tester_requests: requests.map { it.slice(*FIELDS) } }
  end

  def destroy
    TesterRequest.where(id: params[:id]).delete_all
    head :no_content
  end
end
