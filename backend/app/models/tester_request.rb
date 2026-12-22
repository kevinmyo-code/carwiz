class TesterRequest < ApplicationRecord
  include SealedColumns

  KEPT_FOR = 365.days
  MOST = 2_000
  DIGEST_PURPOSE = "tester_request_email_digest"
  TRIES_BESIDE_AN_OLDER_SERVER = 3

  seals :name, :email

  scope :expired, ->(now = Time.current) { where(asked_at: ...(now - KEPT_FOR)) }
  scope :without_digest, -> { where(email_digest: nil) }

  def self.digest(email)
    OpenSSL::HMAC.hexdigest("SHA256", Rails.application.key_generator.generate_key(DIGEST_PURPOSE, 32), email)
  end

  def self.keep(answers, tries: TRIES_BESIDE_AN_OLDER_SERVER)
    email_digest = digest(answers.fetch(:email))
    transaction(requires_new: true) do
      give_digest(answers.fetch(:email), email_digest)
      next false if where("email_digest IS DISTINCT FROM ?", email_digest).count >= MOST
      upsert({ **answers, email_digest:, asked_at: Time.current }, unique_by: :email_digest)
      true
    end
  rescue ActiveRecord::RecordNotUnique
    (tries -= 1).positive? ? retry : raise
  end

  def self.give_digest(email, email_digest)
    undigested = without_digest.where(arel_table[:email].eq(plain_email(email)))
    exists?(email_digest:) ? undigested.delete_all : undigested.update_all(email_digest:)
  end

  def self.plain_email(email)
    Arel::Nodes::BindParam.new(ActiveRecord::Relation::QueryAttribute.new("email", email, ActiveModel::Type::String.new))
  end

  private_class_method :give_digest, :plain_email

  def seal_plain_columns
    twin = self.class.where.not(id:).lock.find_by(email_digest: kept_beside_the_seal.fetch(:email_digest))
    return delete if twin&.asked_at&.after?(asked_at)
    twin&.delete
    super
  end

  def kept_beside_the_seal = { email_digest: self.class.digest(email) }
end
