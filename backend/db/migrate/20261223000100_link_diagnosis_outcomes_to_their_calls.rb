class LinkDiagnosisOutcomesToTheirCalls < ActiveRecord::Migration[8.1]
  def change
    add_reference :diagnosis_outcomes, :call_transcript, foreign_key: { on_delete: :nullify }
    add_column :diagnosis_outcomes, :guess_version, :string, limit: 40
  end
end
