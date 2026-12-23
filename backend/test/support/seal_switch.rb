module SealSwitch
  module_function

  def with_seal(on)
    kept = Rails.configuration.x.second_lock_on
    Rails.configuration.x.second_lock_on = on
    yield
  ensure
    Rails.configuration.x.second_lock_on = kept
  end

  def with_secret_key_base(secret)
    kept = Rails.application.config.secret_key_base
    Rails.application.config.secret_key_base = secret
    yield
  ensure
    Rails.application.config.secret_key_base = kept
  end

  def stored(record, column)
    record.class.with_connection { it.select_value(record.class.sanitize_sql([ "SELECT #{column} FROM #{record.class.table_name} WHERE id = ?", record.id ])) }
  end

  def store(record, column, text)
    record.class.with_connection { it.update(record.class.sanitize_sql([ "UPDATE #{record.class.table_name} SET #{column} = ? WHERE id = ?", text, record.id ])) }
  end
end
