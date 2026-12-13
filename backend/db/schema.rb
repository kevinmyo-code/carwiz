# This file is auto-generated from the current state of the database. Instead
# of editing this file, please use the migrations feature of Active Record to
# incrementally modify your database, and then regenerate this schema definition.
#
# This file is the source Rails uses to define your schema when running `bin/rails
# db:schema:load`. When creating a new database, `bin/rails db:schema:load` tends to
# be faster and is potentially less error prone than running all of your
# migrations from scratch. Old migrations may fail to apply correctly if those
# migrations use external dependencies or application code.
#
# It's strongly recommended that you check this file into your version control system.

ActiveRecord::Schema[8.1].define(version: 2026_12_13_000001) do
  # These are extensions that must be enabled in order to support this database
  enable_extension "pg_catalog.plpgsql"

  create_table "consults", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "findings_hmac", limit: 64
    t.string "why", limit: 40, null: false
    t.date "day", null: false
    t.text "answer"
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["install_id", "day"], name: "index_consults_on_install_id_and_day"
    t.index ["install_id", "findings_hmac"], name: "index_consults_on_install_id_and_findings_hmac"
    t.check_constraint "(findings_hmac)::text ~ '^[0-9a-f]{64}$'::text", name: "findings_hmac_is_a_digest"
  end

  create_table "installs", id: :uuid, default: -> { "gen_random_uuid()" }, force: :cascade do |t|
    t.string "token_digest", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["token_digest"], name: "index_installs_on_token_digest", unique: true
  end

  create_table "turn_records", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "turn_id", limit: 100, null: false
    t.text "user_text", null: false
    t.text "otto_text", null: false
    t.jsonb "tool_calls", null: false
    t.jsonb "step_ms", null: false
    t.string "model", null: false
    t.string "prompt_version", null: false
    t.string "vin_hmac", limit: 64
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["install_id", "turn_id"], name: "index_turn_records_on_install_id_and_turn_id", unique: true
    t.check_constraint "(vin_hmac)::text ~ '^[0-9a-f]{64}$'::text", name: "vin_hmac_is_a_digest"
  end

  create_table "usage_turns", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "turn_id", limit: 100, null: false
    t.date "day", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.integer "requests", default: 1, null: false
    t.integer "charges", default: 1, null: false
    t.index ["install_id", "day"], name: "index_usage_turns_on_install_id_and_day"
    t.index ["install_id", "turn_id"], name: "index_usage_turns_on_install_id_and_turn_id", unique: true
  end

  add_foreign_key "consults", "installs"
  add_foreign_key "turn_records", "installs"
  add_foreign_key "usage_turns", "installs"
end
