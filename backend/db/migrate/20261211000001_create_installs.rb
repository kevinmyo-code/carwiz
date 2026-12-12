class CreateInstalls < ActiveRecord::Migration[8.1]
  def change
    create_table :installs, id: :uuid do |t|
      t.string :token_digest, null: false, index: { unique: true }
      t.timestamps
    end
  end
end
