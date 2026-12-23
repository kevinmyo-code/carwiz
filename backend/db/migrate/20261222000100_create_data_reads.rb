class CreateDataReads < ActiveRecord::Migration[8.1]
  def change
    create_table :data_reads do |t|
      t.string :dataset, null: false, limit: 40
      t.datetime :hour, null: false
      t.integer :reads, null: false
      t.bigint :rows, null: false
      t.datetime :last_at, null: false
      t.index %i[dataset hour], unique: true
      t.check_constraint "reads > 0", name: "reads_are_positive"
      t.check_constraint "rows >= 0", name: "rows_are_not_negative"
    end
  end
end
