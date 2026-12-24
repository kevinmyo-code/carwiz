class TesterRequest < ApplicationRecord
  include SealedColumns

  KEPT_FOR = 365.days
  MOST = 2_000
  DIGEST_PURPOSE = "tester_request_email_digest"
  ONE_MORE_ASK = Arel.sql("asked_again = tester_requests.asked_again + 1").freeze
  TRIES_BESIDE_AN_OLDER_SERVER = 3

  seals :name, :email

  scope :expired, ->(now = Time.current) { where(asked_at: ...(now - KEPT_FOR)) }

  def self.digest(email)
    OpenSSL::HMAC.hexdigest("SHA256", Rails.application.key_generator.generate_key(DIGEST_PURPOSE, 32), email)
  end

  def self.keep(answers, tries: TRIES_BESIDE_AN_OLDER_SERVER)
    email = answers.fetch(:email)
    email_digest = digest(email)
    transaction(requires_new: true) do
      where(email_digest: nil).where(stored_as_plain(email)).update_all(email_digest:)
      next false if where("email_digest IS DISTINCT FROM ?", email_digest).count >= MOST
      upsert({ **answers, email_digest:, asked_at: Time.current }, unique_by: :email_digest, on_duplicate: ONE_MORE_ASK)
      true
    end
  rescue ActiveRecord::RecordNotUnique
    (tries -= 1).positive? ? retry : raise
  end

  def self.stored_as_plain(email)
    arel_table[:email].eq(Arel::Nodes::BindParam.new(ActiveRecord::Relation::QueryAttribute.new("email", email, ActiveModel::Type::String.new)))
  end

  private_class_method :stored_as_plain

  def kept_beside_the_seal = { email_digest: self.class.digest(email) }
end
