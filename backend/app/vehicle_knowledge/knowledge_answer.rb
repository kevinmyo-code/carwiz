module KnowledgeAnswer
  SOURCES = [
    { evidence: "Recall", name: "NHTSA recalls", url: "#{NhtsaTransport::HOST}/recalls/recallsByVehicle" },
    { evidence: "OwnerReports", name: "NHTSA owner complaints", url: "#{NhtsaTransport::HOST}/complaints/complaintsByVehicle" }
  ].freeze

  def self.found(match, pack)
    {
      matched_as: match.kind,
      make: pack.make,
      model_year: pack.model_year,
      nhtsa_models: pack.nhtsa_models,
      fetched_at: pack.fetched_at.iso8601,
      stale: !NhtsaCache.fresh?(pack),
      recalls: pack.recalls.map { recall(it) },
      complaints: complaints(pack),
      sources: SOURCES
    }
  end

  def self.recall(row)
    row.slice(:campaign_number, :component, :summary, :consequence, :remedy, :park_it, :park_outside, :over_the_air, :filed_under)
      .merge(evidence: "Recall", reported_on: row.reported_on.iso8601)
  end

  def self.complaints(pack)
    components = pack.complaint_counts.map do |row|
      row.slice(:component, :complaints, :crashes, :fires, :injuries, :deaths).merge(newest_filed_on: row.newest_filed_on.iso8601)
    end
    { evidence: "OwnerReports", total: pack.complaints_total, components: }
  end
end
