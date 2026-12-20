class CreateDiagnosisOutcomes < ActiveRecord::Migration[8.1]
  def change
    create_table :diagnosis_outcomes do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :outcome_id, null: false, limit: 36
      t.jsonb :car, null: false
      t.jsonb :codes, null: false
      t.jsonb :ranked, null: false
      t.string :fixed, null: false, limit: 40
      t.string :result, null: false, limit: 20
      t.integer :days_to_result, null: false
      t.string :app_version, null: false, limit: 40
      t.string :platform, null: false, limit: 20
      t.datetime :uploaded_at, null: false
      t.check_constraint "days_to_result >= 0", name: "days_to_result_is_not_negative"
    end
    add_index :diagnosis_outcomes, [ :install_id, :outcome_id ], unique: true
    add_index :diagnosis_outcomes, :uploaded_at
  end
end
