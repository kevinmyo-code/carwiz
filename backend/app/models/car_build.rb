class CarBuild < ApplicationRecord
  ID = /\A[A-Za-z0-9_-]{22}\z/
  PHOTOS = 20..108
  DAILY_LIMIT = 3
  SILENT_AFTER = 4.hours
  SILENT = "builder_silent"
  GIVEN_UP = "given_up"

  Invalid = Class.new(StandardError)
  Missing = Class.new(StandardError)
  Settled = Class.new(StandardError)
  OneAtATime = Class.new(StandardError)
  TooManyToday = Class.new(StandardError)
  AllInstallsLimit = Class.new(StandardError)

  belongs_to :install

  enum :state, { waiting: "waiting", ready: "ready", failed: "failed" }, validate: true

  scope :started_on, ->(day) { where(created_at: day.all_day) }
  scope :running, ->(now = Time.current) { waiting.where(created_at: (now - SILENT_AFTER)..) }

  class << self
    def id?(value) = value.is_a?(String) && value.match?(ID)

    def ask(install, body, day: Date.current)
      build_id, photos = fields!(body)
      install.held do
        asked = install.car_builds.find_by(build_id:)
        next asked.still_running! if asked
        allow!(install, day)
        install.car_builds.create!(build_id:, photos:)
      end
    rescue ActiveRecord::RecordNotUnique
      raise Invalid, "build_id is not free"
    end

    def finish(outcome)
      build = find_by(build_id: outcome.build_id) || raise(Missing)
      build.with_lock do
        raise Missing if build.reason == GIVEN_UP
        build.update!(state: outcome.state, reason: outcome.reason, seconds: outcome.seconds, finished_at: Time.current) if build.waiting?
      end
    rescue ActiveRecord::RecordNotFound
      raise Missing
    end

    def finished_for(install)
      installs = install.user_id ? Install.where(user_id: install.user_id) : install
      ready.where(install: installs).count
    end

    private

    def fields!(body)
      raise Invalid, "a build holds exactly build_id and photos" unless body.keys.sort == %w[build_id photos]
      raise Invalid, "build_id must be 22 base64url characters" unless id?(body["build_id"])
      raise Invalid, "photos must be #{PHOTOS.min} to #{PHOTOS.max}" unless body["photos"].is_a?(Integer) && PHOTOS.cover?(body["photos"])
      body.values_at("build_id", "photos")
    end

    def allow!(install, day)
      raise OneAtATime if install.car_builds.running.exists?
      raise TooManyToday if install.car_builds.started_on(day).count >= DAILY_LIMIT
      raise AllInstallsLimit unless CarBuildDay.take(day)
    end
  end

  def still_running!
    raise Settled unless waiting? && !silent?
    self
  end

  def give_up! = with_lock { update!(state: :failed, reason: GIVEN_UP, finished_at: Time.current) if waiting? }

  def shown = { build_id:, state: silent? ? :failed : state, reason: silent? ? SILENT : reason }

  private

  def silent? = waiting? && created_at < SILENT_AFTER.ago
end
