class Install < ApplicationRecord
  ROBOT_GONE_AFTER = 1.day

  class Gone < StandardError; end

  belongs_to :user, optional: true
  before_destroy :queue_report_issue_deletions, prepend: true
  has_many :usage_turns, dependent: :delete_all
  has_many :knowledge_lookup_hours, dependent: :delete_all
  has_many :consults, dependent: :delete_all
  has_many :feedbacks, dependent: :delete_all
  has_many :call_transcripts, dependent: :delete_all
  has_many :diagnosis_outcomes, dependent: :delete_all
  has_many :diagnostic_logs, dependent: :delete_all
  has_many :voice_talks, dependent: :delete_all
  has_one :app_check, dependent: :delete
  has_one :push_registration, dependent: :delete
  has_many :watched_cars, dependent: :delete_all
  has_many :push_sends, dependent: :delete_all
  has_many :car_transfers, dependent: :delete_all
  has_many :car_builds, dependent: :delete_all

  enum :device, { phone: "phone", test_lab: "test_lab", likely_test_lab: "likely_test_lab" }, validate: true

  scope :marked_by_app_check, -> do
    joins(:app_check).merge(AppCheck.with_robot_signs)
      .where("app_checks.checked_at < installs.created_at + make_interval(secs => ?)", ROBOT_GONE_AFTER.to_i)
  end
  scope :robots, -> { where.not(device: :phone).or(where(id: marked_by_app_check.select(:id))) }
  scope :people, -> { where.not(id: robots.select(:id)) }

  def self.register(device: :phone)
    token = SecureRandom.base58(32)
    [ create!(token_digest: digest(token), device:), token ]
  end

  def self.authenticate(token)
    find_by(token_digest: digest(token))
  end

  def self.digest(token)
    OpenSSL::Digest::SHA256.hexdigest(token)
  end

  def settle_device_guess
    phone! if likely_test_lab? && created_at.before?(ROBOT_GONE_AFTER.ago)
  end

  def forget!
    held { destroy! }
  end

  def issue_sign_in_nonce(now)
    nonce = SignInNonce.issue
    held { update!(sign_in_nonce_digest: SignInNonce.digest(nonce), sign_in_nonce_expires_at: now + SignInNonce::VALID_FOR) }
    nonce
  end

  def take_sign_in_nonce(now)
    held do
      digest = sign_in_nonce_digest if sign_in_nonce_expires_at&.after?(now)
      update!(sign_in_nonce_digest: nil, sign_in_nonce_expires_at: nil)
      digest
    end
  end

  def sign_in_as(identity, sealed_apple_token: nil, attempts: 2)
    found = User.signed_in_as(identity, sealed_apple_token:)
    held { update!(user: found.user) }
    found
  rescue ActiveRecord::InvalidForeignKey
    restore_attributes
    (attempts -= 1).positive? ? retry : raise
  end

  def sign_out = held { update!(user: nil) }

  def forget_account!
    User.transaction do
      owner = User.lock.find_by(id: user_id)
      linked = owner ? Install.where(user_id: owner.id).lock.order(:id).to_a : []
      raise why_unlinked unless linked.any? { it.id == id }
      linked.each(&:destroy!)
      owner.destroy!
      AppleRevocation.queue(owner)
    end
  end

  def with_account
    User.transaction do
      owner = User.lock.find_by(id: user_id)
      raise why_unlinked unless owner && self.class.exists?(id:, user_id: owner.id)
      yield owner
    end
  end

  def why_unlinked = self.class.exists?(id) ? User::NotSignedIn : Gone

  def still_kept!
    raise Gone unless self.class.exists?(id)
  end

  def turns_on(day, kind)
    usage_turns.where(day:, kind:).sum(:charges)
  end

  def count_turn(turn_id, day:, cap:)
    held do
      counted = usage_turns.find_by(turn_id:)
      raise TurnCap::OtherKind, "turn_id was counted as a #{counted.kind} turn" if counted && counted.kind != cap.kind
      outcome = TurnCount.decide(counted:, used: turns_on(day, cap.kind), limit: cap.limit)
      case outcome
      when :counted then usage_turns.create!(turn_id:, day:, kind: cap.kind)
      when :repeated then counted.repeat!
      when :recharged then counted.recharge!(day)
      end
      TurnCount.new(outcome:, used: turns_on(day, cap.kind), cap:)
    end
  end

  def take_voice_key(day:)
    cap = TurnCap.voice_key
    held do
      outcome = voice_key_outcome(day, cap)
      usage_turns.create!(turn_id: "voice-key-#{SecureRandom.uuid}", day:, kind: cap.kind) if outcome == :counted
      TurnCount.new(outcome:, used: turns_on(day, cap.kind), cap:)
    end
  end

  def talk_seconds_on(day) = voice_talks.where(day:).sum(:seconds)

  def report_talk(call_id, seconds:, day:)
    held do
      unbooked = seconds - voice_talks.where(call_id:).sum(:seconds)
      booked = [ unbooked, TalkAllowance.of(self, day:).bookable_s ].min
      if booked.positive?
        talk = voice_talks.find_or_initialize_by(call_id:, day:)
        talk.update!(seconds: talk.seconds.to_i + booked)
      end
      TalkAllowance.of(self, day:)
    end
  end

  def register_push(registration, cars)
    held do
      PushRegistration.forget(PushRegistration.holding(registration["token"]).where.not(install_id: id).pluck(:install_id))
      (push_registration || build_push_registration).update!(registration)
      WatchedCar.replace(id, cars)
    end
  end

  def forget_push = held { PushRegistration.forget(id) }

  def count_knowledge_lookup(at:)
    KnowledgeLookupHour.count!(id, at:)
  rescue ActiveRecord::InvalidForeignKey
    raise Gone
  end

  def reserve_consult(findings_hmac, why:, day:)
    held do
      consults.clear_expired_answers
      saved = findings_hmac && consults.answered.where(findings_hmac:).order(created_at: :desc).first
      running = findings_hmac && consults.running.exists?(findings_hmac:)
      outcome = ConsultSlot.decide(saved:, running:, used: consults.where(day:).count, limit: Consult::DAILY_LIMIT)
      outcome = :all_installs_refused if outcome == :reserved && !ConsultDay.take(day)
      consult = outcome == :reserved ? consults.create!(findings_hmac:, why:, day:) : saved
      ConsultSlot.new(outcome:, consult:, used: consults.where(day:).count, limit: Consult::DAILY_LIMIT)
    end
  end

  def keep_app_check(verdict, platform:, at:)
    held do
      check = app_check || build_app_check
      check.update!(platform:, **verdict.to_h, checked_at: at) unless check.passed?
      check
    end
  end

  def keep_transcript(fields, day:)
    keep_once(call_transcripts, "call_id", fields, today: call_transcripts.uploaded_on(day), limit: CallTranscript::DAILY_LIMIT, all_installs_full: CallTranscript.all_installs_full?(day))
  end

  def lock_transcript_id(call_id) = call_transcripts.lock("FOR KEY SHARE").where(call_id:).pick(:id)

  def rate_call(call_id, rating) = held { call_transcripts.where(call_id:).update_all(rating).positive? }

  def keep_diagnostic_log(fields, day:)
    keep_once(diagnostic_logs, "batch_id", fields, today: diagnostic_logs.uploaded_on(day), limit: DiagnosticLog::DAILY_LIMIT, all_installs_full: DiagnosticLog.all_installs_full?(day))
  end

  def keep_outcome(fields, day:)
    keep_once(diagnosis_outcomes, "outcome_id", fields, today: diagnosis_outcomes.first_seen_on(day), limit: DiagnosisOutcome::DAILY_LIMIT)
  end

  def keep_latest_outcome(kase, day:)
    held do
      fields = kase.except("call_id").merge("call_transcript_id" => lock_transcript_id(kase["call_id"]))
      count = keep_outcome(fields, day:)
      next count unless count.outcome == :repeated
      diagnosis_outcomes.find_by!(outcome_id: fields["outcome_id"]).update!(fields.merge("uploaded_at" => Time.current))
      count.with(outcome: :replaced)
    end
  end

  def keep_feedback(fields, day:)
    held do
      today = feedbacks.uploaded_on(day)
      outcome = UploadCount.decide(repeated: fields["report_id"].present? && feedbacks.exists?(report_id: fields["report_id"]), used: today.count, limit: Feedback::DAILY_LIMIT, all_installs_full: Feedback.all_installs_full?(day))
      feedback = feedbacks.create!(fields) if outcome == :stored
      FeedbackCount.new(outcome:, feedback:, used: today.count, limit: Feedback::DAILY_LIMIT)
    end
  end

  def keep_once(uploads, key, fields, today:, limit:, all_installs_full: false)
    held do
      outcome = UploadCount.decide(repeated: uploads.exists?(key => fields[key]), used: today.count, limit:, all_installs_full:)
      uploads.create!(fields.merge("uploaded_at" => Time.current)) if outcome == :stored
      UploadCount.new(outcome:, used: today.count, limit:)
    end
  end

  def voice_key_outcome(day, cap)
    return :daily_limit if turns_on(day, cap.kind) >= cap.limit
    VoiceKeyDay.take(day) ? :counted : :all_installs_limit
  end

  def queue_report_issue_deletions = FeedbackIssueDeletion.queue(feedbacks.lock.pluck(:github_issue).compact)

  def held(&)
    with_lock(&)
  rescue ActiveRecord::RecordNotFound
    raise Gone
  end
end
