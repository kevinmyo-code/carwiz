class RepairCasesController < ActionController::API
  include AdminRead

  PAGE = 200

  rescue_from SharingTerms::UnknownUse do |unknown|
    render json: { error: unknown.message }, status: :bad_request
  end

  def index
    use = params[:use]
    rows = page(RepairCases.allowing(use), :last_sent_at, PAGE)
    render json: {
      use:,
      wordings: SharingTerms::WORDINGS.map { it.to_h.merge(from: it.from.iso8601) },
      without_permission: RepairCases.without_permission(use),
      cases: rows.map { RepairCase.new(it).to_h },
      next: next_page(rows, :last_sent_at, PAGE)
    }
  end
end
