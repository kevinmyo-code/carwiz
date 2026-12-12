class CreateUsageTurns < ActiveRecord::Migration[8.1]
  def change
    create_table :usage_turns do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :turn_id, null: false, limit: 100
      t.date :day, null: false
      t.timestamps
    end
    add_index :usage_turns, [ :install_id, :turn_id ], unique: true
    add_index :usage_turns, [ :install_id, :day ]
  end
end
