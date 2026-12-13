class KnowledgeLookupHour < ApplicationRecord
  PER_HOUR = 30

  def self.count!(install_id, at:)
    hour = at.beginning_of_hour
    where(install_id:, hour: ...hour).delete_all
    counted = upsert(
      { install_id:, hour:, lookups: 1 },
      unique_by: %i[install_id hour], on_duplicate: Arel.sql("lookups = knowledge_lookup_hours.lookups + 1"), returning: :lookups
    )
    counted.sole.fetch("lookups")
  end
end
