NhtsaPack = Data.define(:recalls, :complaint_counts, :complaints_total) do
  def self.fetch(api, make:, model_year:, nhtsa_models:)
    recalls_asked = nhtsa_models.map { |model| NhtsaAtOnce.ask { api.recalls(make:, model:, model_year:) } }
    complaints_asked = nhtsa_models.map { |model| NhtsaAtOnce.ask { api.complaints(make:, model:, model_year:) } }
    recalls = recalls_asked.flat_map(&:value!)
      .group_by(&:campaign_number).values.map { |filed| filed.first.with(filed_under: filed.flat_map(&:filed_under).uniq) }
    complaints = complaints_asked.flat_map(&:value!).uniq(&:odi_number)
    new(recalls:, complaint_counts: ComplaintTally.by_component(complaints), complaints_total: complaints.length)
  end
end
