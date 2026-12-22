module DayUploads
  extend ActiveSupport::Concern

  included do
    scope :uploaded_on, ->(day) { where(uploaded_at: day.all_day) }
  end

  class_methods do
    def all_installs_full?(day)
      uploads = uploaded_on(day)
      uploads.count >= self::ALL_INSTALLS_DAILY_LIMIT || uploads.sum(self::STORED_BYTES) >= self::ALL_INSTALLS_DAILY_BYTES
    end
  end
end
