class CreateTesterRequests < ActiveRecord::Migration[8.1]
  def change
    create_table :tester_requests do |t|
      t.string :name, null: false, limit: 80
      t.string :email, null: false, limit: 254
      t.string :phone, null: false, limit: 10
      t.string :car_make, null: false, limit: 40
      t.integer :car_year, null: false
      t.string :reason, limit: 20
      t.datetime :asked_at, null: false
      t.index :email, unique: true
      t.index :asked_at
    end
  end
end
