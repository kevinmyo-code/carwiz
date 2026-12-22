class DeleteInstallRowsWithTheInstall < ActiveRecord::Migration[8.1]
  TABLES = %i[call_transcripts consults diagnosis_outcomes diagnostic_logs feedbacks knowledge_lookup_hours usage_turns voice_talks].freeze

  def change
    TABLES.each do |table|
      remove_foreign_key table, :installs
      add_foreign_key table, :installs, on_delete: :cascade
    end
  end
end
