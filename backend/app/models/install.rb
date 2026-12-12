class Install < ApplicationRecord
  has_many :usage_turns

  def self.register
    token = SecureRandom.base58(32)
    [ create!(token_digest: digest(token)), token ]
  end

  def self.authenticate(token)
    find_by(token_digest: digest(token))
  end

  def self.digest(token)
    OpenSSL::Digest::SHA256.hexdigest(token)
  end

  def turns_on(day)
    usage_turns.where(day:).count
  end

  def count_turn(turn_id, day:, limit:)
    with_lock do
      outcome = TurnCount.decide(
        repeated: usage_turns.exists?(turn_id:),
        used: turns_on(day),
        limit:
      )
      usage_turns.create!(turn_id:, day:) if outcome == :counted
      TurnCount.new(outcome:, used: turns_on(day), limit:)
    end
  end

  def store_turn_records(records)
    rows = records.uniq { it["turn_id"] }.map { it.merge("install_id" => id) }
    TurnRecord.insert_all(rows, unique_by: %i[install_id turn_id], returning: :turn_id).length
  end
end
