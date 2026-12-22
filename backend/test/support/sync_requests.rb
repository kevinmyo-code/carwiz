module SyncRequests
  SMALLEST = 29

  def signed_in(subject)
    register.tap { link(it, subject) }
  end

  def link(token, subject)
    Install.authenticate(token).update!(user: User.find_or_create_by!(provider: "google", subject:))
  end

  def user_of(token) = Install.authenticate(token).user

  def ask_key(token)
    post "/sync/key", headers: bearer(token)
    response.parsed_body
  end

  def key_id_of(token) = ask_key(token).fetch("key_id")

  def push(token, records, after:, key_id: key_id_of(token), store: "garage")
    post "/sync/#{store}", params: { key_id:, after:, records: }, headers: bearer(token), as: :json
    response.parsed_body
  end

  def pull(token, after:, key_id: key_id_of(token), store: "garage")
    get "/sync/#{store}", params: { key_id:, after: }, headers: bearer(token)
    response.parsed_body
  end

  def record_id(name) = Base64.urlsafe_encode64(OpenSSL::Digest::MD5.digest(name), padding: false)

  def sealed(content, size: SMALLEST) = [ content.ljust(size, ".").b ].pack("m0")

  def record(name, content = name, **) = { id: record_id(name), sealed: sealed(content, **) }

  def deleted(name) = { id: record_id(name), sealed: nil }

  def as_pulled(*records) = records.map(&:stringify_keys)

  def fill(token, count, store: "garage", size: SMALLEST)
    SyncedRecord.connection.execute(SyncedRecord.sanitize_sql([ <<~SQL, { user_id: user_of(token).id, store:, size:, count: } ]))
      INSERT INTO synced_records (user_id, store, number, record_id, sealed, updated_at)
      SELECT :user_id, :store, n, rtrim(translate(encode(decode(md5('filler-' || n), 'hex'), 'base64'), '+/', '-_'), '='), convert_to(repeat('x', :size), 'UTF8'), now()
      FROM generate_series(1, :count) n
    SQL
  end
end
