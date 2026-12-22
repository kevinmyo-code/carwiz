class WatchedCar < ApplicationRecord
  CAR = %i[make model model_year].freeze

  belongs_to :install
  belongs_to :push_registration, foreign_key: :install_id, primary_key: :install_id, inverse_of: false

  def self.replace(install_id, cars)
    kept = where(install_id:).to_a
    wanted = cars.map { it.slice(*CAR) }
    where(install_id:).where.not(id: kept.select { wanted.include?(it.car) }.map(&:id)).delete_all
    added = wanted - kept.map(&:car)
    insert_all(added.map { it.merge(install_id:) }) if added.any?
  end

  def car = CAR.to_h { [ it, public_send(it) ] }
end
