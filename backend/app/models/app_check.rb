class AppCheck < ApplicationRecord
  ROBOT_SIGNS = %w[
    device_not_trusted
    phone_api_not_available
    phone_cannot_bind_to_service
    phone_play_store_not_found
    phone_play_services_not_found
    phone_play_store_account_not_found
  ].freeze

  belongs_to :install

  enum :outcome, { passed: "passed", failed: "failed", undecided: "undecided" }, validate: true

  scope :with_robot_signs, -> { where("app_checks.reasons ?| ARRAY[:signs]", signs: ROBOT_SIGNS) }
end
