class AddAskedAgainToTesterRequests < ActiveRecord::Migration[8.1]
  def change
    add_column :tester_requests, :asked_again, :integer, null: false, default: 0
  end
end
