class AddSignInToInstalls < ActiveRecord::Migration[8.1]
  def change
    add_reference :installs, :user, type: :uuid, foreign_key: true, index: true
    add_column :installs, :sign_in_nonce_digest, :string, limit: 64
    add_column :installs, :sign_in_nonce_expires_at, :datetime
    add_check_constraint :installs, "(sign_in_nonce_digest IS NULL) = (sign_in_nonce_expires_at IS NULL)", name: "sign_in_nonce_is_whole"
  end
end
