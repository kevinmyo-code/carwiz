class AddGradeToDiagnosisOutcomes < ActiveRecord::Migration[8.1]
  def change
    add_column :diagnosis_outcomes, :grade, :string, limit: 20
  end
end
