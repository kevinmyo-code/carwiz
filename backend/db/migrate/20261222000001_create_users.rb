class CreateUsers < ActiveRecord::Migration[8.1]
  def change
    create_table :users, id: :uuid do |t|
      t.string :provider, null: false, limit: 20
      t.string :subject, null: false, limit: 255
      t.string :name, limit: 80
      t.timestamps
      t.check_constraint "provider IN ('google', 'apple')", name: "provider_is_known"
      t.check_constraint "subject <> ''", name: "subject_is_not_empty"
    end
    add_index :users, [ :provider, :subject ], unique: true
  end
end
