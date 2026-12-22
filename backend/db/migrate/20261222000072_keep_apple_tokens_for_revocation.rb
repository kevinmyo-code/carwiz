class KeepAppleTokensForRevocation < ActiveRecord::Migration[8.1]
  def change
    add_column :users, :sealed_apple_token, :text
    create_table :apple_revocations do |t|
      t.text :sealed_token, null: false
      t.datetime :created_at, null: false
    end
  end
end
