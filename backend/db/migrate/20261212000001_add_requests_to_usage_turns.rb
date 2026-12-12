class AddRequestsToUsageTurns < ActiveRecord::Migration[8.1]
  def change
    add_column :usage_turns, :requests, :integer, null: false, default: 1
    add_column :usage_turns, :charges, :integer, null: false, default: 1
  end
end
