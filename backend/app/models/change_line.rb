class ChangeLine
  STORES = %w[garage memory].freeze
  PAGE_RECORDS = 200
  PAGE_BYTES = 1_000_000
  MAX_BYTES = 20_000_000
  MAX_ROWS = 50_000
  SEALED_BYTES = "COALESCE(SUM(octet_length(sealed)), 0)".freeze
  PAGE_COLUMNS = [
    :record_id, :number, :sealed,
    "COALESCE(SUM(octet_length(sealed)) OVER (ORDER BY number ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS bytes_before",
    "LEAD(number) OVER (ORDER BY number) IS NOT NULL AS more"
  ].freeze

  StartOver = Class.new(StandardError)
  Full = Class.new(StandardError)

  class WentBack < StartOver
    attr_reader :key_id

    def initialize(key_id)
      @key_id = key_id
      super("the phone has seen more changes than the line holds")
    end
  end

  class Behind < StandardError
    attr_reader :head

    def initialize(head)
      @head = head
      super("the phone has not seen every change")
    end
  end

  Page = Data.define(:head, :more, :records)

  def initialize(user, store)
    @user = user
    @store = store
  end

  def pull(key_id:, after:)
    newest_or_start_over(key_id, after)
    newer = rows.where("number > ?", after).select(*PAGE_COLUMNS).order(:number).limit(PAGE_RECORDS)
    records = SyncedRecord.from(newer, :synced_records).where("bytes_before <= ?", PAGE_BYTES).order(:number).to_a
    Page.new(head: records.last&.number || after, more: records.last&.more || false, records:)
  end

  def push(key_id:, after:, records:)
    newest = newest_or_start_over(key_id, after)
    raise Behind.new(newest) if after < newest
    raise Full unless fits?(records)

    numbered = records.each.with_index(newest + 1).map { |record, number| { user_id: @user.id, store: @store, number:, **record } }
    SyncedRecord.upsert_all(numbered, unique_by: %i[user_id store record_id])
    newest + records.size
  end

  private

  def rows = @user.synced_records.where(store: @store)

  def newest_or_start_over(key_id, after)
    raise StartOver unless SyncKey.exists?(id: key_id, user_id: @user.id)
    newest = rows.maximum(:number) || 0
    raise WentBack.new(key_id) if after > newest
    newest
  end

  def fits?(records)
    kept_rows, kept_bytes = rows.where.not(record_id: records.pluck(:record_id)).pick(Arel.sql("COUNT(*)"), Arel.sql(SEALED_BYTES))
    kept_rows + records.size <= MAX_ROWS && kept_bytes + records.sum { it[:sealed].to_s.bytesize } <= MAX_BYTES
  end
end
