class AddDayIndexesForExpiry < ActiveRecord::Migration[8.1]
  disable_ddl_transaction!

  def change
    add_index :usage_turns, :day, algorithm: :concurrently
    add_index :voice_talks, :day, algorithm: :concurrently
    add_index :consults, :day, algorithm: :concurrently
  end
end
