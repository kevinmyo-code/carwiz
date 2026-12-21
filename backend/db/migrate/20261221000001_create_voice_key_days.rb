class CreateVoiceKeyDays < ActiveRecord::Migration[8.1]
  def change
    create_table :voice_key_days, id: false do |t|
      t.date :day, null: false, primary_key: true
      t.integer :minted, null: false
      t.check_constraint "minted > 0", name: "minted_is_positive"
    end
  end
end
