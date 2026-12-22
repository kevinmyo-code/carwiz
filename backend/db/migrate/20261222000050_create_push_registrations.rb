class CreatePushRegistrations < ActiveRecord::Migration[8.1]
  def change
    create_table :push_registrations do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: { unique: true }
      t.string :token, null: false, limit: 4096
      t.string :platform, null: false, limit: 20
      t.string :time_zone, null: false, limit: 64
      t.string :app_version, null: false, limit: 32
      t.boolean :recall_alerts, null: false
      t.timestamps
      t.check_constraint "platform IN ('android', 'ios')", name: "push_platform_is_known"
    end
    add_index :push_registrations, "md5(token)", unique: true, name: "index_push_registrations_on_token"

    create_table :watched_cars do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: false
      t.string :make, null: false, limit: 64
      t.string :model, null: false, limit: 64
      t.integer :model_year, null: false
      t.string :known_campaigns, array: true, null: false, default: []
      t.datetime :baselined_at
      t.timestamps
    end
    add_index :watched_cars, [ :install_id, :make, :model, :model_year ], unique: true, name: "index_watched_cars_on_install_and_car"

    create_table :push_sends do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: false
      t.string :kind, null: false, limit: 20
      t.datetime :sent_at, null: false
    end
    add_index :push_sends, [ :install_id, :sent_at ]
    add_index :push_sends, :sent_at
  end
end
