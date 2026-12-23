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
  end

  def seal_row(model, id)
    model.transaction { model.lock.find_by(id:)&.seal_plain_columns } ? :sealed : :nothing_left_to_seal
  rescue StandardError => error
    Rails.logger.error("seal_plain_rows failed table=#{model.table_name} id=#{id} error=#{error.class}")
    :failed
  end
end
