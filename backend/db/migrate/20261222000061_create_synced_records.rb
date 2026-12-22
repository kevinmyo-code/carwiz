class CreateSyncedRecords < ActiveRecord::Migration[8.1]
  def change
    create_table :synced_records do |t|
      t.references :user, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: false
      t.string :store, null: false, limit: 10
      t.string :record_id, null: false, limit: 22
      t.bigint :number, null: false
      t.binary :sealed
      t.datetime :updated_at, null: false
      t.check_constraint "store IN ('garage', 'memory')", name: "store_is_known"
      t.check_constraint "number > 0", name: "number_is_positive"
    end
    add_index :synced_records, [ :user_id, :store, :record_id ], unique: true
    add_index :synced_records, [ :user_id, :store, :number ], unique: true
  end
end
