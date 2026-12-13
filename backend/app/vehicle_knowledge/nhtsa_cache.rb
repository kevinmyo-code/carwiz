module NhtsaCache
  FRESH_FOR = 7.days

  def self.fresh?(record) = record.fetched_at > FRESH_FOR.ago
end
