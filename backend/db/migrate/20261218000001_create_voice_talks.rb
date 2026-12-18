class CreateVoiceTalks < ActiveRecord::Migration[8.1]
  def change
    create_table :voice_talks do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :call_id, null: false, limit: 100
      t.date :day, null: false
      t.integer :seconds, null: false
      t.timestamps
      t.check_constraint "seconds >= 0", name: "talk_is_not_negative"
    end
    add_index :voice_talks, [ :install_id, :call_id ], unique: true
    add_index :voice_talks, [ :install_id, :day ]
  end
end
