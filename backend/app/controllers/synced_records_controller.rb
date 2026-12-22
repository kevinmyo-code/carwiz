class SyncedRecordsController < SyncController
  rescue_from(SyncForm::Invalid) { refuse_invalid(it.message) }
  rescue_from(ChangeLine::StartOver) { refuse(:conflict, :start_over) }
  rescue_from(ChangeLine::WentBack) do
    SyncKey.renew_id(it.key_id)
    refuse(:conflict, :start_over, why: :went_back)
  end
  rescue_from(ChangeLine::Behind) { refuse(:conflict, :behind, head: it.head) }
  rescue_from(ChangeLine::Full) { refuse(:content_too_large, :full) }

  def index
    page = ChangeLine.new(user, params[:store]).pull(**SyncForm.pull(request.query_parameters))
    log(:ok, outcome: :pulled, records: page.records.size, more: page.more)
    render json: { head: page.head, more: page.more, records: page.records.map(&:for_phone) }
  end

  def create
    push = SyncForm.push(request_body)
    bytes = push[:records].sum { it[:sealed].to_s.bytesize }
    return refuse(:too_many_requests, :too_many_sync_bytes) unless upload_allowed?(bytes)

    head = install.with_account { ChangeLine.new(it, params[:store]).push(**push) }
    count_stored(bytes)
    log(:ok, outcome: :pushed, records: push[:records].size, deleted: push[:records].count { it[:sealed].nil? })
    render json: { head: }
  end
end
