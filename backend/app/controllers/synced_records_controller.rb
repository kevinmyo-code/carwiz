class SyncedRecordsController < SyncController
  rescue_from(SyncForm::Invalid) { refuse_invalid(it.message) }
  rescue_from(ChangeLine::StartOver) { refuse(:conflict, :start_over) }
  rescue_from(ChangeLine::Behind) { refuse(:conflict, :behind, head: it.head) }
  rescue_from(ChangeLine::Full) { refuse(:content_too_large, :full) }

  def index
    page = ChangeLine.new(user, params[:store]).pull(**SyncForm.pull(request.query_parameters))
    log(:ok, outcome: :pulled, records: page.records.size, more: page.more)
    render json: { head: page.head, more: page.more, records: page.records.map(&:for_phone) }
  end

  def create
    push = SyncForm.push(request.request_parameters)
    head = install.with_account { ChangeLine.new(it, params[:store]).push(**push) }
    log(:ok, outcome: :pushed, records: push[:records].size, deleted: push[:records].count { it[:sealed].nil? })
    render json: { head: }
  end
end
