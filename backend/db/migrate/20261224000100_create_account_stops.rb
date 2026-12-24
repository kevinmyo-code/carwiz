class CreateAccountStops < ActiveRecord::Migration[8.1]
  def change
    create_table :account_stops do |t|
      t.string :service, limit: 20, null: false
      t.string :reason, limit: 20, null: false
      t.datetime :filed_at
      t.index %i[service reason], unique: true
    end
  end
end
