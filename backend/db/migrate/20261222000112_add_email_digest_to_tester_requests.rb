class AddEmailDigestToTesterRequests < ActiveRecord::Migration[8.1]
  def change
    add_column :tester_requests, :email_digest, :string, limit: 64
    add_index :tester_requests, :email_digest, unique: true
  end
end
