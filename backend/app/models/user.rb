class User < ApplicationRecord
  include SealedColumns

  NotSignedIn = Class.new(StandardError)
  Found = Data.define(:user, :new_user)

  seals :name

  has_many :installs
  has_one :sync_key
  has_many :synced_records

  def self.signed_in_as(identity, sealed_apple_token: nil)
    user = create_or_find_by!(provider: identity.provider, subject: identity.subject) { it.sealed_apple_token = sealed_apple_token }
    new_user = user.previously_new_record?
    user.update!(sealed_apple_token:) if sealed_apple_token && !new_user
    Found.new(user:, new_user:)
  end

  def rename(name)
    with_lock { update!(name:) }
  rescue ActiveRecord::RecordNotFound
    raise Install::Gone
  end

  def profile = { user_id: id, name: }
end
