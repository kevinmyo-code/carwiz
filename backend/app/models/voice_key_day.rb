class VoiceKeyDay < ApplicationRecord
  KEPT_FOR = CallTranscript::KEPT_FOR
  TAKE = <<~SQL.squish
    INSERT INTO voice_key_days (day, minted) VALUES (:day, 1)
    ON CONFLICT (day) DO UPDATE SET minted = voice_key_days.minted + 1 WHERE voice_key_days.minted < :limit
    RETURNING minted
  SQL

  scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }

  def self.minted_on(day) = where(day:).pick(:minted).to_i

  def self.used_up?(day) = minted_on(day) >= TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT

  def self.take(day, limit: TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT)
    limit.positive? && with_connection { it.exec_query(sanitize_sql([ TAKE, { day:, limit: } ]), "VoiceKeyDay Take").rows.any? }
  end
end
