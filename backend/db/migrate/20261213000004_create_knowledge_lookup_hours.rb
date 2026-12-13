class CreateKnowledgeLookupHours < ActiveRecord::Migration[8.1]
  def change
    create_table :knowledge_lookup_hours do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.datetime :hour, null: false
      t.integer :lookups, null: false, default: 1
    end
    add_index :knowledge_lookup_hours, [ :install_id, :hour ], unique: true
  end
end
