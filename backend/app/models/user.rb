class User < ApplicationRecord
  NotSignedIn = Class.new(StandardError)
  Found = Data.define(:user, :new_user)

  has_many :installs
  has_one :sync_key
  has_many :synced_records

  def self.signed_in_as(identity)
    user = create_or_find_by!(provider: identity.provider, subject: identity.subject)
    Found.new(user:, new_user: user.previously_new_record?)
  end

  def rename(name)
    with_lock { update!(name:) }
  rescue ActiveRecord::RecordNotFound
    raise Install::Gone
  end

  def profile = { user_id: id, name: }
end
