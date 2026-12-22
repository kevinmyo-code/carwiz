class DataRead < ApplicationRecord
  KEPT_FOR = 365.days
  SHOWN_DAYS = 30

  scope :expired, ->(now = Time.current) { where(hour: ...(now - KEPT_FOR)) }

  def self.record(dataset, rows:, at: Time.current)
    added = "reads = data_reads.reads + 1, rows = data_reads.rows + excluded.rows, last_at = greatest(data_reads.last_at, excluded.last_at)"
    upsert({ dataset:, hour: at.beginning_of_hour, reads: 1, rows:, last_at: at }, unique_by: %i[dataset hour], on_duplicate: Arel.sql(added))
  end

  def self.lately(today)
    where(hour: (today - (SHOWN_DAYS - 1)).beginning_of_day..)
      .group(:dataset).order(Arel.sql("max(last_at) DESC"), :dataset)
      .pluck(:dataset, Arel.sql("sum(reads)"), Arel.sql("sum(rows)::bigint"), Arel.sql("max(last_at)"))
      .map { |dataset, reads, rows, last_at| { dataset:, reads:, rows:, last_at: last_at.utc.iso8601 } }
  end
end
