require "json"
require "openssl"
require_relative "google_service_account"

FcmAccount = Data.define(:project_id, :service) do
  def self.parse(value, name: "FCM_SERVICE_ACCOUNT_JSON")
    service = GoogleServiceAccount.parse(value, name:)
    return nil unless service
    project_id = JSON.parse(value)["project_id"]
    raise ArgumentError, "#{name} must name the Firebase project in project_id" unless project_id.is_a?(String) && project_id.present?
    new(project_id:, service:)
  end
end
