class PushRegistration < ApplicationRecord
  belongs_to :install

  scope :holding, ->(token) { where("md5(token) = md5(?)", token) }

  def self.forget(install_ids)
    transaction do
      where(install_id: install_ids).delete_all
      WatchedCar.where(install_id: install_ids).delete_all
    end
  end
end
