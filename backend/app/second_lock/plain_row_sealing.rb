module PlainRowSealing
  BATCH = 100
  MODELS = -> { [ CallTranscript, Feedback, Consult, User, TesterRequest ] }

  module_function

  def seal_all
    return Rails.logger.info("seal_plain_rows skipped why=switched_off") unless Rails.configuration.x.second_lock_on
    MODELS.call.each { seal_table(it) }
  end

  def seal_table(model)
    outcomes = model.holding_plain_text.select(:id).find_each(batch_size: BATCH).map { seal_row(model, it.id) }
    Rails.logger.info("seal_plain_rows table=#{model.table_name} sealed=#{outcomes.count(:sealed)} failed=#{outcomes.count(:failed)}")
    erase_old_versions(model) if outcomes.include?(:sealed)
  end

  def seal_row(model, id)
    model.transaction { model.lock.find_by(id:)&.seal_plain_columns } ? :sealed : :nothing_left_to_seal
  rescue StandardError => error
    Rails.logger.error("seal_plain_rows failed table=#{model.table_name} id=#{id} error=#{error.class}")
    :failed
  end

  # CONSTRAINT: VACUUM FULL keeps the old version of a row while an older transaction is open, and autovacuum opens some. An ALTER TABLE that rewrites the table keeps no old version, and Postgres skips the rewrite when the new value is the bare column.
  def erase_old_versions(model)
    table, column = model.quoted_table_name, model.columns_hash.fetch(model.encrypted_attributes.first.to_s)
    model.with_connection do
      it.execute("ALTER TABLE #{table} ALTER COLUMN #{column.name} TYPE #{column.sql_type} USING (#{column.name}::text || '')::#{column.sql_type}")
      it.execute("ANALYZE #{table}")
    end
    Rails.logger.info("seal_plain_rows table=#{model.table_name} old_versions=erased")
  rescue StandardError => error
    Rails.logger.error("seal_plain_rows table=#{model.table_name} old_versions=kept error=#{error.class}")
  end
end
