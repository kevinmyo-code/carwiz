class CarTransfer < ApplicationRecord
  include DayUploads

  OPEN_FOR = 6.days
  OPEN_AT_ONCE = 10
  ALL_INSTALLS_DAILY_LIMIT = 500
  ALL_INSTALLS_DAILY_BYTES = 150.megabytes
  STORED_BYTES = "pg_column_size(sealed)"
  SEALED_BYTES = 29..3_000_000
  CLAIM = /\A[A-Za-z0-9_-]{43}\z/
  FIELDS = %w[claim sealed].freeze

  Invalid = Class.new(StandardError)
  Missing = Class.new(StandardError)
  Own = Class.new(StandardError)
  Taken = Class.new(StandardError)
  TooMany = Class.new(StandardError)
  FullToday = Class.new(StandardError)

  alias_attribute :uploaded_at, :created_at

  belongs_to :install

  scope :expired, ->(now = Time.current) { where(created_at: ..(now - OPEN_FOR)) }
  scope :live, ->(now = Time.current) { where("created_at > ?", now - OPEN_FOR) }

  class << self
    def offer(install, body)
      raise Invalid, "the offer must hold exactly claim and sealed" unless body.keys.sort == FIELDS
      claim_digest = digest(claim!(body["claim"]))
      sealed = sealed!(body["sealed"])
      install.held do
        raise TooMany if install.car_transfers.live.where(received_at: nil).count >= OPEN_AT_ONCE
        raise FullToday if all_installs_full?(Date.current)
        install.car_transfers.create!(code: SecureRandom.urlsafe_base64(16), claim_digest:, sealed:, app_confirmed: install.app_check&.passed? || false)
      end
    end

    def claimed(code, claim)
      transfer = live.find_by(code:)
      raise Missing unless transfer && ActiveSupport::SecurityUtils.secure_compare(transfer.claim_digest, digest(claim!(claim)))
      transfer
    end

    private

    def claim!(value)
      raise Invalid, "claim must be 43 base64url characters" unless value.is_a?(String) && value.match?(CLAIM)
      value
    end

    def sealed!(value)
      bytes = value.unpack1("m0") if value.is_a?(String)
      raise Invalid, "sealed must be #{SEALED_BYTES.min} to #{SEALED_BYTES.max} bytes in base64" unless bytes && SEALED_BYTES.cover?(bytes.bytesize)
      bytes
    rescue ArgumentError
      raise Invalid, "sealed is not strict base64"
    end

    def digest(claim) = OpenSSL::Digest::SHA256.hexdigest(claim)
  end

  def expires_at = created_at + OPEN_FOR

  def for_seller = { state:, expires_at: expires_at.iso8601 }

  def open_for(buyer)
    raise Own if sent_by?(buyer)
    raise Taken unless free_for?(buyer) && sealed
    { sealed: [ sealed ].pack("m0"), app_confirmed:, sent_at: created_at.iso8601, expires_at: expires_at.iso8601 }
  end

  def take(buyer)
    raise Own if sent_by?(buyer)
    locked do
      raise Taken unless free_for?(buyer)
      update!(taken_by: buyer.id)
    end
  end

  def receive(buyer)
    locked do
      raise Taken unless taken_by == buyer.id
      update!(sealed: nil, received_at: Time.current) if sealed
    end
  end

  def cancel
    locked do
      raise Taken if taken_by
      destroy!
    end
  end

  private

  def state
    return :received if received_at
    taken_by ? :taken : :waiting
  end

  def sent_by?(buyer) = buyer == install || (buyer.user_id.present? && buyer.user_id == install.user_id)

  def free_for?(buyer) = taken_by.nil? || taken_by == buyer.id

  def locked(&)
    with_lock(&)
  rescue ActiveRecord::RecordNotFound
    raise Missing
  end
end
