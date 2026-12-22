class CreateCarTransfers < ActiveRecord::Migration[8.1]
  def change
    create_table :car_transfers do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }
      t.string :code, null: false, limit: 22, index: { unique: true }
      t.string :claim_digest, null: false, limit: 64
      t.binary :sealed
      t.boolean :app_confirmed, null: false
      t.uuid :taken_by
      t.datetime :received_at
      t.datetime :created_at, null: false, index: true
      t.check_constraint "(sealed IS NULL) = (received_at IS NOT NULL)", name: "sealed_until_received"
    end
  end
end
