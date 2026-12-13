class CreateVehicleKnowledgePacks < ActiveRecord::Migration[8.1]
  def change
    create_table :vehicle_knowledge_packs do |t|
      t.string :make, null: false, limit: 64
      t.integer :model_year, null: false
      t.string :nhtsa_models, array: true, null: false
      t.integer :complaints_total, null: false
      t.datetime :fetched_at, null: false
      t.timestamps
    end
    add_index :vehicle_knowledge_packs, [ :make, :model_year, :nhtsa_models ], unique: true, name: "index_vehicle_knowledge_packs_on_vehicle"

    create_table :pack_recalls do |t|
      t.references :vehicle_knowledge_pack, null: false, foreign_key: { on_delete: :cascade }, index: false
      t.string :campaign_number, null: false
      t.string :component, null: false
      t.text :summary, null: false
      t.text :consequence, null: false
      t.text :remedy, null: false
      t.date :reported_on, null: false
      t.boolean :park_it, null: false
      t.boolean :park_outside, null: false
      t.boolean :over_the_air, null: false
      t.string :filed_under, array: true, null: false
    end
    add_index :pack_recalls, [ :vehicle_knowledge_pack_id, :campaign_number ], unique: true, name: "index_pack_recalls_on_pack_and_campaign"

    create_table :pack_complaint_counts do |t|
      t.references :vehicle_knowledge_pack, null: false, foreign_key: { on_delete: :cascade }, index: false
      t.string :component, null: false
      t.integer :complaints, null: false
      t.integer :crashes, null: false
      t.integer :fires, null: false
      t.integer :injuries, null: false
      t.integer :deaths, null: false
      t.date :newest_filed_on, null: false
    end
    add_index :pack_complaint_counts, [ :vehicle_knowledge_pack_id, :component ], unique: true, name: "index_pack_complaint_counts_on_pack_and_component"
  end
end
