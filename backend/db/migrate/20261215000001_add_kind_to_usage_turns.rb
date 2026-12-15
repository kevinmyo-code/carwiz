class AddKindToUsageTurns < ActiveRecord::Migration[8.1]
  def change
    add_column :usage_turns, :kind, :string, limit: 10, null: false, default: "user"
  end
end
