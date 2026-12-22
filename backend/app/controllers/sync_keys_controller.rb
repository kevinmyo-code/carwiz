class SyncKeysController < SyncController
  def create
    secret = Rails.configuration.x.sync_key_secret
    return refuse(:service_unavailable, :sync_not_configured) unless secret

    sync_key = install.with_account { SyncKey.of(it, secret:) }
    key = sync_key.unwrap(secret)
    log(:ok, outcome: :given, new_key: sync_key.previously_new_record?)
    render json: { user_id: sync_key.user_id, key_id: sync_key.id, key: [ key ].pack("m0") }
  rescue SyncKey::DoesNotOpen
    log(:service_unavailable, severity: :error, outcome: :refused, why: :secret_does_not_open_the_stored_key)
    render json: { error: :sync_not_configured }, status: :service_unavailable
  end
end
