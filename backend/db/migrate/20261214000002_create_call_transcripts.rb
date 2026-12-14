class CreateCallTranscripts < ActiveRecord::Migration[8.1]
  def change
    create_table :call_transcripts do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :call_id, null: false, limit: 100
      t.jsonb :turns, null: false
      t.integer :turns_withheld, null: false
      t.jsonb :tools, null: false
      t.datetime :started_at, null: false
      t.integer :length_ms, null: false
      t.string :app_version, null: false, limit: 40
      t.string :platform, null: false, limit: 20
      t.datetime :uploaded_at, null: false
      t.check_constraint "length_ms >= 0", name: "length_is_not_negative"
      t.check_constraint "turns_withheld >= 0", name: "withheld_is_not_negative"
    end
    add_index :call_transcripts, [ :install_id, :call_id ], unique: true
    add_index :call_transcripts, :uploaded_at
    add_index :call_transcripts, :started_at
  end
end
