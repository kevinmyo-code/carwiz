class KeepOpenDiagnosisOutcomes < ActiveRecord::Migration[8.1]
  def change
    add_column :diagnosis_outcomes, :symptom, :string, limit: 40
    add_column :diagnosis_outcomes, :proof, :string, limit: 20
    add_column :diagnosis_outcomes, :created_at, :datetime
    reversible do |direction|
      direction.up { execute("UPDATE diagnosis_outcomes SET proof = 'scan', created_at = uploaded_at") }
    end
    change_column_null :diagnosis_outcomes, :created_at, false
    change_column_null :diagnosis_outcomes, :fixed, true
    change_column_null :diagnosis_outcomes, :days_to_result, true
  end
end
