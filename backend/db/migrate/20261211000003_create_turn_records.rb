class CreateTurnRecords < ActiveRecord::Migration[8.1]
  def change
    create_table :turn_records do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :turn_id, null: false, limit: 100
      t.text :user_text, null: false
      t.text :otto_text, null: false
      t.jsonb :tool_calls, null: false
      t.jsonb :step_ms, null: false
      t.string :model, null: false
      t.string :prompt_version, null: false
      t.string :vin_sha256, limit: 64
      t.timestamps
      t.check_constraint "vin_sha256 ~ '^[0-9a-f]{64}$'", name: "vin_sha256_is_a_digest"
    end
    add_index :turn_records, [ :install_id, :turn_id ], unique: true
  end
end
