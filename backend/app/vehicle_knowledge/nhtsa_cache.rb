module NhtsaCache
  FRESH_FOR = 7.days

  def self.fresh?(record) = record.fetched_at > FRESH_FOR.ago

  def self.read(lock_name, kept:, refresh:)
    AdvisoryLock.hold(lock_name) do
      record = kept.call
      next record if record && fresh?(record)
      begin
        refresh.call
      rescue NhtsaApi::Unavailable
        raise unless record
        record
      end
    end
  end
end
