class CreateDiagnosticLogs < ActiveRecord::Migration[8.1]
  def change
    create_table :diagnostic_logs do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :batch_id, null: false, limit: 64
      t.string :app_version, null: false, limit: 40
      t.string :platform, null: false, limit: 20
      t.integer :dropped, null: false
      t.jsonb :lines, null: false
      t.integer :lines_withheld, null: false
      t.boolean :crashed, default: false, null: false
      t.datetime :first_at, null: false
      t.datetime :last_at, null: false
      t.datetime :uploaded_at, null: false
      t.check_constraint "dropped >= 0", name: "dropped_is_not_negative"
      t.check_constraint "lines_withheld >= 0", name: "lines_withheld_is_not_negative"
    end
    add_index :diagnostic_logs, [ :install_id, :batch_id ], unique: true
    add_index :diagnostic_logs, :uploaded_at
    add_index :diagnostic_logs, :uploaded_at, where: "crashed", name: "index_diagnostic_logs_on_uploaded_at_when_crashed"
  end
end
