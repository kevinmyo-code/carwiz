class DropTurnRecords < ActiveRecord::Migration[8.1]
  def change
    drop_table :turn_records do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :turn_id, null: false, limit: 100
      t.text :user_text, null: false
      t.text :otto_text, null: false
      t.jsonb :tool_calls, null: false
      t.jsonb :step_ms, null: false
      t.string :model, null: false
      t.string :prompt_version, null: false
      t.string :vin_hmac, limit: 64
      t.timestamps
      t.check_constraint "vin_hmac ~ '^[0-9a-f]{64}$'", name: "vin_hmac_is_a_digest"
      t.index [ :install_id, :turn_id ], unique: true
    end
  end
end
