require "test_helper"

class DataCatalogTest < ActiveSupport::TestCase
  CATALOG = YAML.load_file(Rails.root.join("config/data_catalog.yml")).freeze
  TABLES = CATALOG.fetch("tables").freeze
  RAILS_OWN = %w[schema_migrations ar_internal_metadata].freeze
  OWNERS = { "install_id" => "installs", "user_id" => "users" }.freeze
  NEVER = "never".freeze
  WAYS_TO_GO = %w[with step days queue request].freeze
  MAY_STAY = %w[public link usage].freeze
  SEALED_LABELS = %w[words identity].freeze
  LISTS_NO_KEYS = %w[plain server].freeze
  NEW_COLLECTION = "It can be new collection, so check docs/privacy-policy.md, docs/play/data-safety.md, and docs/app-store/app-privacy.md too.".freeze
  CHECKED_AT_THE_DOOR = {
    "call_transcripts.turns" => CallTranscriptForm::TURN_FIELDS,
    "call_transcripts.log" => CallTranscriptForm::LOG_FIELDS,
    "call_transcripts.tool_answers" => CallTranscriptForm::TOOL_ANSWER_FIELDS,
    "call_transcripts.car" => CallTranscriptForm::CAR_RULES.keys,
    "diagnosis_outcomes.car" => DiagnosisOutcomeForm::CAR_RULES.keys,
    "diagnosis_outcomes.evidence" => CaseEvidenceForm::FIELDS.keys,
    "diagnosis_outcomes.evidence.before" => CaseEvidenceForm::SNAPSHOT_FIELDS.keys,
    "diagnosis_outcomes.evidence.before.freeze_frame" => CaseEvidenceForm::FRAME_FIELDS,
    "diagnosis_outcomes.evidence.before.readings" => CaseEvidenceForm::SUMMARY_FIELDS,
    "diagnosis_outcomes.evidence.after" => CaseEvidenceForm::SNAPSHOT_FIELDS.keys,
    "diagnosis_outcomes.evidence.after.freeze_frame" => CaseEvidenceForm::FRAME_FIELDS,
    "diagnosis_outcomes.evidence.after.readings" => CaseEvidenceForm::SUMMARY_FIELDS,
    "diagnostic_logs.lines" => DiagnosticLogForm::LINE_FIELDS
  }.freeze

  test "the catalog lists every table of the database and no other" do
    assert_none(stored_tables - TABLES.keys) do
      "#{it} is not in config/data_catalog.yml. Label its columns there and say how its rows go away. #{NEW_COLLECTION}"
    end
    assert_none(TABLES.keys - stored_tables) { "#{it} is in the catalog, and the database has no such table." }
  end

  test "every stored column has exactly one label" do
    stored = stored_tables.flat_map { |table| columns(table).map { "#{table}.#{it}" } }
    labelled = stored_tables.flat_map { |table| labelled_columns(table).map { "#{table}.#{it}" } }

    assert_none(stored - labelled) { "#{it} needs a label in config/data_catalog.yml. #{NEW_COLLECTION}" }
    assert_none(labelled - stored) { "#{it} has a label, and the database has no such column." }
    assert_none(labelled.tally.select { |_, labels| labels > 1 }.keys) { "#{it} is labelled more than once. Keep the label that fits." }
  end

  test "every column labelled words or identity is one that its model seals, and no other column is" do
    Rails.application.eager_load!
    labelled = TABLES.keys.flat_map { |table| fields(table).values_at(*SEALED_LABELS).compact.flatten.map { "#{table}.#{it}" } }
    sealed = ApplicationRecord.descendants.flat_map { |model| model.encrypted_attributes.to_a.map { "#{model.table_name}.#{it}" } }

    assert_none(labelled - sealed) do
      "#{it} is labelled #{SEALED_LABELS.join(" or ")}, and its model does not seal it. Include SealedColumns in the model and name the column in `seals`. The column must be text or jsonb, because a sealed value is longer."
    end
    assert_none(sealed - labelled) { "#{it} is sealed, so label it #{SEALED_LABELS.join(" or ")}, or take it out of its model's `seals`." }
  end

  test "the daily expiry seals the old rows of every model that seals a column" do
    Rails.application.eager_load!
    sealing = ApplicationRecord.descendants.select { it.encrypted_attributes.present? }

    assert_none(sealing - PlainRowSealing::MODELS.call) { "#{it} seals a column, and nothing seals its old rows. Add it to PlainRowSealing::MODELS." }
  end

  test "every label that the catalog uses is explained" do
    used = [ CATALOG.fetch("in_every_table"), *TABLES.keys.map { fields(it) } ].flat_map(&:keys).uniq

    assert_none(used.reject { CATALOG.fetch("labels")[it].present? }) { "The catalog uses the label #{it}, and its `labels` do not explain it." }
  end

  test "every table says how its rows go away" do
    assert_none(TABLES.keys.reject { clear?(gone(it)) }) do
      "#{it} says `gone: #{gone(it).inspect}`. It must say `never`, or one or more of `with`, `step` with `days`, `queue`, and `request`."
    end
  end

  test "rows about an install or a user go away with it, by foreign keys that delete them" do
    owned = stored_tables.excluding("installs").index_with { OWNERS.slice(*columns(it)) }.select { |_, owners| owners.any? }

    assert_none(owned.reject { |table, owners| owners.value?(ways("with")[table]) }) do |table, owners|
      "#{table} has #{owners.keys.join(" and ")}, so its `gone` must say `with: #{owners.values.join("` or `with: ")}`."
    end
    assert_none(ways("with").reject { |table, owner| deleted_with(table).include?(owner) }) do |table, owner|
      "#{table} says `with: #{owner}`, and no foreign key with ON DELETE CASCADE on a NOT NULL column leads from it to #{owner}."
    end
  end

  test "each expiry step deletes from the one table that names it, once a row is as old as the catalog says" do
    steps = ways("step")

    assert_none(DailyExpiry::EXPIRING.keys - steps.values) { "DailyExpiry::EXPIRING has the step #{it}, and no table in the catalog names it." }
    assert_none(steps.values - DailyExpiry::EXPIRING.keys) { "The catalog names the step #{it}, and DailyExpiry::EXPIRING has no such step." }
    assert_none(steps.reject { |table, step| expiring_model(step).table_name == table }) do |table, step|
      "#{table} names the step #{step}, which deletes from #{expiring_model(step).table_name}."
    end
    assert_none(steps.reject { |table, step| kept_for(expiring_model(step)) == ways("days")[table]&.days }) do |table, step|
      "#{table} says `days: #{ways("days")[table]}`, and #{expiring_model(step)} keeps its rows for #{kept_for(expiring_model(step)).inspect}."
    end
  end

  test "every model whose rows expire has a step in the daily expiry" do
    Rails.application.eager_load!
    expiring = ApplicationRecord.descendants.select { it.respond_to?(:expired) }

    assert_none(expiring - DailyExpiry::EXPIRING.keys.map { expiring_model(it) }) do
      "#{it} has an `expired` scope, and nothing deletes its rows. Give it a step in DailyExpiry::EXPIRING, and name the step in the catalog."
    end
  end

  test "the daily expiry works every queue that the catalog names" do
    worked = steps_of_one_run

    assert_none(ways("queue").reject { |_, step| worked.include?(step) }) do |table, step|
      "#{table} says `queue: #{step}`, and DailyExpiry.run_once runs no such step. It runs #{worked.join(", ")}."
    end
  end

  test "every request that deletes a row is a route" do
    assert_none(ways("request").reject { |_, request| route?(request) }) do |table, request|
      "#{table} says `request: #{request}`, and the server has no such route."
    end
  end

  test "only public data, links, and counts about no install or user may stay for good" do
    kept = TABLES.keys.select { gone(it) == NEVER }.index_with { (fields(it).keys - MAY_STAY) + (fields(it).values.flatten & OWNERS.keys) }

    assert_none(kept.select { |_, reasons| reasons.any? }) do |table, reasons|
      "#{table} says `gone: never`, and it holds #{reasons.join(" and ")}, so its rows must go away."
    end
  end

  test "every jsonb column says what is inside it" do
    stored = stored_tables.flat_map { |table| database.columns(table).select { it.type == :jsonb }.map { "#{table}.#{it.name}" } }
    described = TABLES.keys.flat_map { |table| inside(table).keys.reject { it.include?(".") }.map { "#{table}.#{it}" } }

    assert_none(stored - described) { "#{it} is jsonb, so the table's `inside` must say what it holds. #{NEW_COLLECTION}" }
    assert_none(described - stored) { "#{it} is in `inside`, and the database has no such jsonb column." }
  end

  test "the keys inside a jsonb column are the keys that its form lets in" do
    described = TABLES.keys.flat_map { |table| inside(table).map { |path, held| [ "#{table}.#{path}", held ] } }.to_h
    listed, unlisted = described.partition { |_, held| held.is_a?(Array) }.map(&:to_h)

    assert_none(unlisted.reject { |_, held| LISTS_NO_KEYS.include?(held) }) do |path, held|
      "#{path} says #{held.inspect}. It must list its keys, or say `plain` or `server`."
    end
    assert_none(listed.keys - CHECKED_AT_THE_DOOR.keys) do
      "#{it} lists keys that this test compares with no constant. Add the constant that its form checks to CHECKED_AT_THE_DOOR. #{NEW_COLLECTION}"
    end
    assert_none(CHECKED_AT_THE_DOOR.except(*listed.keys)) do |path, keys|
      "#{path} must list its keys. Its form lets in #{keys.sort.join(", ")}. #{NEW_COLLECTION}"
    end
    assert_none(listed.reject { |path, keys| keys.sort == CHECKED_AT_THE_DOOR.fetch(path).sort }) do |path, keys|
      "#{path} lists #{keys.sort.join(", ")}, and its form lets in #{CHECKED_AT_THE_DOOR.fetch(path).sort.join(", ")}. #{NEW_COLLECTION}"
    end
  end

  private

  def assert_none(wrong, &problem) = assert(wrong.empty?, wrong.map(&problem).join("\n"))

  def database = ActiveRecord::Base.lease_connection

  def stored_tables = database.tables - RAILS_OWN

  def columns(table) = database.columns(table).map(&:name)

  def fields(table) = TABLES.dig(table, "fields").to_h

  def inside(table) = TABLES.dig(table, "inside").to_h

  def gone(table) = TABLES.dig(table, "gone")

  def ways(way) = TABLES.keys.index_with { gone(it).is_a?(Hash) ? gone(it)[way] : nil }.compact

  def clear?(gone)
    return gone == NEVER unless gone.is_a?(Hash)
    said = gone.compact.keys
    said.any? && (said - WAYS_TO_GO).empty? && said.include?("step") == said.include?("days")
  end

  def labelled_columns(table)
    fields(table).values.flatten + (CATALOG.fetch("in_every_table").values.flatten & columns(table))
  end

  def deleted_with(table, seen = [])
    parents = database.foreign_keys(table).select { cascades?(table, it) }.map(&:to_table) - seen
    parents | parents.flat_map { deleted_with(it, seen | parents) }
  end

  def cascades?(table, key)
    key.on_delete == :cascade && database.columns(table).none? { it.null && Array(key.column).include?(it.name) }
  end

  def expiring_model(step) = DailyExpiry::EXPIRING.fetch(step).call.klass

  def kept_for(model) = %i[KEPT_FOR OPEN_FOR].find { model.const_defined?(it) }&.then { model.const_get(it) }

  def steps_of_one_run
    run = DailyExpiry.method(:run)
    names = []
    DailyExpiry.define_singleton_method(:run) do |name, &work|
      names << name
      run.call(name, &work)
    end
    DailyExpiry.run_once
    names
  ensure
    DailyExpiry.define_singleton_method(:run, run)
  end

  def route?(request)
    verb, path = request.split
    Rails.application.routes.recognize_path(path, method: verb)
  rescue ActionController::RoutingError
    false
  end
end
