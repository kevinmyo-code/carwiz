require "json"
require "openssl"

module FcmAccount
  Account = Data.define(:project_id, :client_email, :private_key)

  def self.parse(value)
    return nil if value.blank?
    json = JSON.parse(value)
    Account.new(project_id: json.fetch("project_id"), client_email: json.fetch("client_email"), private_key: OpenSSL::PKey::RSA.new(json.fetch("private_key")))
  rescue JSON::ParserError, KeyError, TypeError, OpenSSL::PKey::PKeyError => error
    raise ArgumentError, "FCM_SERVICE_ACCOUNT_JSON must be a Google service account JSON key with project_id, client_email, and an RSA private_key: #{error.class}"
  end
end
