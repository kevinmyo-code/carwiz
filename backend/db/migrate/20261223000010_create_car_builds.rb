class CreateCarBuilds < ActiveRecord::Migration[8.1]
  def change
    create_table :car_builds do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }
      t.string :build_id, null: false, limit: 22, index: { unique: true }
      t.string :state, null: false, default: "waiting", limit: 7
      t.string :reason, limit: 40
      t.integer :photos, null: false
      t.integer :seconds
      t.datetime :finished_at
      t.datetime :created_at, null: false, index: true
      t.check_constraint "(state = 'waiting') = (finished_at IS NULL)", name: "waiting_until_finished"
      t.check_constraint "(state = 'failed') = (reason IS NOT NULL)", name: "reason_only_when_failed"
    end
  end
end
