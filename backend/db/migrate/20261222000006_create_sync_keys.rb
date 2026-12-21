class CreateSyncKeys < ActiveRecord::Migration[8.1]
  def change
    create_table :sync_keys, id: :uuid do |t|
      t.references :user, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: { unique: true }
      t.text :wrapped_key, null: false
      t.datetime :created_at, null: false
    end
  end
end
