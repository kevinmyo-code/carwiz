class Install < ApplicationRecord
  class Gone < StandardError; end

  has_many :usage_turns, dependent: :delete_all
  has_many :turn_records, dependent: :delete_all
  has_many :knowledge_lookup_hours, dependent: :delete_all
  has_many :consults, dependent: :delete_all
  has_many :feedbacks, dependent: :delete_all
  has_many :call_transcripts, dependent: :delete_all
  has_many :voice_talks, dependent: :delete_all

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

  def forget!
    held { destroy! }
  end

  def still_kept!
    raise Gone unless self.class.exists?(id)
  end

  def turns_on(day, kind = TurnCap::USER)
    usage_turns.where(day:, kind:).sum(:charges)
  end

  def count_turn(turn_id, day:, cap:)
    held do
      counted = usage_turns.find_by(turn_id:)
      cap = cap.for_turn(counted)
      outcome = TurnCount.decide(counted:, used: turns_on(day, cap.kind), limit: cap.limit)
      case outcome
      when :counted then usage_turns.create!(turn_id:, day:, kind: cap.kind)
      when :repeated then counted.repeat!
      when :recharged then counted.recharge!(day)
      end
      TurnCount.new(outcome:, used: turns_on(day, cap.kind), cap:)
    end
  end

  def talk_seconds_on(day) = voice_talks.where(day:).sum(:seconds)

  def report_talk(call_id, seconds:, day:)
    held do
      talk = voice_talks.find_or_initialize_by(call_id:) { it.day = day }
      talk.update!(seconds: [ talk.seconds.to_i, seconds ].max)
      TalkAllowance.of(self, day:)
    end
  end

  def count_knowledge_lookup(at:)
    KnowledgeLookupHour.count!(id, at:)
  rescue ActiveRecord::InvalidForeignKey
    raise Gone
  end

  def reserve_consult(findings_hmac, why:, day:)
    held do
      consults.expired.delete_all
      saved = findings_hmac && consults.answered.where(findings_hmac:).order(created_at: :desc).first
      running = findings_hmac && consults.running.exists?(findings_hmac:)
      outcome = ConsultSlot.decide(saved:, running:, used: consults.counted.where(day:).count, limit: Consult::DAILY_LIMIT)
      consult = outcome == :reserved ? consults.create!(findings_hmac:, why:, day:) : saved
      ConsultSlot.new(outcome:, consult:, used: consults.counted.where(day:).count, limit: Consult::DAILY_LIMIT)
    end
  end

  def store_turn_records(records)
    rows = records.uniq { it["turn_id"] }.map { it.merge("install_id" => id) }
    TurnRecord.transaction(requires_new: true) do
      TurnRecord.insert_all(rows, unique_by: %i[install_id turn_id], returning: :turn_id).length
    end
  rescue ActiveRecord::InvalidForeignKey
    raise Gone
  end

  def keep_transcript(fields, day:)
    held do
      used = call_transcripts.uploaded_on(day).count
      outcome = TranscriptCount.decide(repeated: call_transcripts.exists?(call_id: fields["call_id"]), used:, limit: CallTranscript::DAILY_LIMIT)
      call_transcripts.create!(fields.merge("uploaded_at" => Time.current)) if outcome == :stored
      TranscriptCount.new(outcome:, used: call_transcripts.uploaded_on(day).count, limit: CallTranscript::DAILY_LIMIT)
    end
  end

  def keep_feedback(fields, day:)
    held do
      used = feedbacks.on(day).count
      kept = used < Feedback::DAILY_LIMIT
      feedbacks.create!(fields) if kept
      FeedbackCount.new(kept:, used: feedbacks.on(day).count, limit: Feedback::DAILY_LIMIT)
    end
  end

  def held(&)
    with_lock(&)
  rescue ActiveRecord::RecordNotFound
    raise Gone
  end
end
