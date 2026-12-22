class CountConsultsThatWereSent < ActiveRecord::Migration[8.1]
  def change
    add_column :consults, :failed, :boolean, null: false, default: false
    create_table :consult_days, id: false do |t|
      t.date :day, null: false, primary_key: true
      t.integer :sent, null: false
      t.check_constraint "sent >= 0", name: "sent_is_not_negative"
    end
  end
end
