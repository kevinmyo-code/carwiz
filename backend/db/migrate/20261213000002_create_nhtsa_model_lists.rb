class CreateNhtsaModelLists < ActiveRecord::Migration[8.1]
  def change
    create_table :nhtsa_model_lists do |t|
      t.string :make, null: false, limit: 64
      t.integer :model_year, null: false
      t.string :models, array: true, null: false
      t.datetime :fetched_at, null: false
      t.timestamps
    end
    add_index :nhtsa_model_lists, [ :make, :model_year ], unique: true
  end
end
