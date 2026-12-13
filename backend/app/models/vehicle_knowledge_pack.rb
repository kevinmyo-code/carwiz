class VehicleKnowledgePack < ApplicationRecord
  has_many :recalls, -> { order(reported_on: :desc, campaign_number: :asc) }, class_name: "PackRecall", dependent: :delete_all
  has_many :complaint_counts, -> { order(complaints: :desc, component: :asc) }, class_name: "PackComplaintCount", dependent: :delete_all

  def self.store(make:, model_year:, nhtsa_models:, fetched:)
    key = { make:, model_year:, nhtsa_models: }
    transaction do
      upsert(key.merge(complaints_total: fetched.complaints_total, fetched_at: Time.current), unique_by: :index_vehicle_knowledge_packs_on_vehicle)
      id = find_by!(key).id
      replace_rows(PackRecall, id, fetched.recalls)
      replace_rows(PackComplaintCount, id, fetched.complaint_counts)
    end
    find_by!(key)
  end

  def self.replace_rows(model, id, rows)
    model.where(vehicle_knowledge_pack_id: id).delete_all
    model.insert_all(rows.map { it.to_h.merge(vehicle_knowledge_pack_id: id) }) if rows.any?
  end
  private_class_method :replace_rows
end
