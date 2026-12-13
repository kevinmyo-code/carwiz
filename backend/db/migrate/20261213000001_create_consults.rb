class CreateConsults < ActiveRecord::Migration[8.1]
  def change
    create_table :consults do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true, index: false
      t.string :findings_hmac, limit: 64
      t.string :why, null: false, limit: 40
      t.date :day, null: false
      t.text :answer
      t.timestamps
    end
    add_index :consults, [ :install_id, :day ]
    add_index :consults, [ :install_id, :findings_hmac ]
    add_check_constraint :consults, "findings_hmac ~ '^[0-9a-f]{64}$'", name: "findings_hmac_is_a_digest"
  end
end
