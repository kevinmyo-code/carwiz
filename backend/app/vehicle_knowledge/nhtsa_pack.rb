NhtsaPack = Data.define(:recalls, :complaint_counts, :complaints_total) do
  def self.fetch(api, make:, model_year:, nhtsa_models:)
    recalls = nhtsa_models.flat_map { api.recalls(make:, model: it, model_year:) }.uniq(&:campaign_number)
    complaints = nhtsa_models.flat_map { api.complaints(make:, model: it, model_year:) }.uniq(&:odi_number)
    new(recalls:, complaint_counts: ComplaintTally.by_component(complaints), complaints_total: complaints.length)
  end
end
