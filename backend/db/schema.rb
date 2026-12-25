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

ActiveRecord::Schema[8.1].define(version: 2026_12_25_000100) do
  # These are extensions that must be enabled in order to support this database
  enable_extension "pg_catalog.plpgsql"

  create_table "account_stops", force: :cascade do |t|
    t.string "service", limit: 20, null: false
    t.string "reason", limit: 20, null: false
    t.datetime "filed_at"
    t.index ["service", "reason"], name: "index_account_stops_on_service_and_reason", unique: true
  end

  create_table "app_checks", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "platform", limit: 20, null: false
    t.string "outcome", limit: 20, null: false
    t.jsonb "reasons", null: false
    t.jsonb "evidence", null: false
    t.datetime "checked_at", null: false
    t.index ["install_id"], name: "index_app_checks_on_install_id", unique: true
    t.check_constraint "(outcome::text = 'passed'::text) = (reasons = '[]'::jsonb)", name: "only_a_pass_has_no_reasons"
    t.check_constraint "jsonb_typeof(evidence) = 'object'::text", name: "evidence_is_an_object"
    t.check_constraint "jsonb_typeof(reasons) = 'array'::text", name: "reasons_are_a_list"
    t.check_constraint "outcome::text = ANY (ARRAY['passed'::character varying, 'failed'::character varying, 'undecided'::character varying]::text[])", name: "outcome_is_known"
    t.check_constraint "platform::text = ANY (ARRAY['android'::character varying, 'ios'::character varying]::text[])", name: "platform_is_known"
  end

  create_table "apple_revocations", force: :cascade do |t|
    t.text "sealed_token", null: false
    t.datetime "created_at", null: false
  end

  create_table "call_transcripts", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "call_id", limit: 100, null: false
    t.jsonb "turns", null: false
    t.integer "turns_withheld", null: false
    t.jsonb "tools", null: false
    t.datetime "started_at", null: false
    t.integer "length_ms", null: false
    t.string "app_version", limit: 40, null: false
    t.string "platform", limit: 20, null: false
    t.datetime "uploaded_at", null: false
    t.jsonb "log", default: [], null: false
    t.integer "log_withheld", default: 0, null: false
    t.jsonb "car"
    t.jsonb "tool_answers", default: [], null: false
    t.integer "tool_answers_withheld", default: 0, null: false
    t.string "rating", limit: 20
    t.string "rating_why", limit: 40
    t.integer "turn_count"
    t.integer "log_lines"
    t.integer "tool_answer_count"
    t.index ["install_id", "call_id"], name: "index_call_transcripts_on_install_id_and_call_id", unique: true
    t.index ["started_at"], name: "index_call_transcripts_on_started_at"
    t.index ["uploaded_at"], name: "index_call_transcripts_on_uploaded_at"
    t.check_constraint "length_ms >= 0", name: "length_is_not_negative"
    t.check_constraint "log_withheld >= 0", name: "log_withheld_is_not_negative"
    t.check_constraint "tool_answers_withheld >= 0", name: "tool_answers_withheld_is_not_negative"
    t.check_constraint "turns_withheld >= 0", name: "withheld_is_not_negative"
  end

  create_table "car_build_days", primary_key: "day", id: :date, force: :cascade do |t|
    t.integer "started", null: false
    t.check_constraint "started > 0", name: "started_is_positive"
  end

  create_table "car_builds", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "build_id", limit: 22, null: false
    t.string "state", limit: 7, default: "waiting", null: false
    t.string "reason", limit: 40
    t.integer "photos", null: false
    t.integer "seconds"
    t.datetime "finished_at"
    t.datetime "created_at", null: false
    t.index ["build_id"], name: "index_car_builds_on_build_id", unique: true
    t.index ["created_at"], name: "index_car_builds_on_created_at"
    t.index ["install_id"], name: "index_car_builds_on_install_id"
    t.check_constraint "(state::text = 'failed'::text) = (reason IS NOT NULL)", name: "reason_only_when_failed"
    t.check_constraint "(state::text = 'waiting'::text) = (finished_at IS NULL)", name: "waiting_until_finished"
  end

  create_table "car_transfers", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "code", limit: 22, null: false
    t.string "claim_digest", limit: 64, null: false
    t.binary "sealed"
    t.boolean "app_confirmed", null: false
    t.uuid "taken_by"
    t.datetime "received_at"
    t.datetime "created_at", null: false
    t.index ["code"], name: "index_car_transfers_on_code", unique: true
    t.index ["created_at"], name: "index_car_transfers_on_created_at"
    t.index ["install_id"], name: "index_car_transfers_on_install_id"
    t.check_constraint "(sealed IS NULL) = (received_at IS NOT NULL)", name: "sealed_until_received"
  end

  create_table "consult_days", primary_key: "day", id: :date, force: :cascade do |t|
    t.integer "sent", null: false
    t.check_constraint "sent >= 0", name: "sent_is_not_negative"
  end

  create_table "consults", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "findings_hmac", limit: 64
    t.string "why", limit: 40, null: false
    t.date "day", null: false
    t.text "answer"
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.boolean "failed", default: false, null: false
    t.jsonb "sources"
    t.index ["day"], name: "index_consults_on_day"
    t.index ["install_id", "day"], name: "index_consults_on_install_id_and_day"
    t.index ["install_id", "findings_hmac"], name: "index_consults_on_install_id_and_findings_hmac"
    t.check_constraint "findings_hmac::text ~ '^[0-9a-f]{64}$'::text", name: "findings_hmac_is_a_digest"
  end

  create_table "data_reads", force: :cascade do |t|
    t.string "dataset", limit: 40, null: false
    t.datetime "hour", null: false
    t.integer "reads", null: false
    t.bigint "rows", null: false
    t.datetime "last_at", null: false
    t.index ["dataset", "hour"], name: "index_data_reads_on_dataset_and_hour", unique: true
    t.check_constraint "reads > 0", name: "reads_are_positive"
    t.check_constraint "rows >= 0", name: "rows_are_not_negative"
  end

  create_table "diagnosis_outcomes", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "outcome_id", limit: 36, null: false
    t.jsonb "car", null: false
    t.jsonb "codes", null: false
    t.jsonb "ranked", null: false
    t.string "fixed", limit: 40
    t.string "result", limit: 20, null: false
    t.integer "days_to_result"
    t.string "app_version", limit: 40, null: false
    t.string "platform", limit: 20, null: false
    t.datetime "uploaded_at", null: false
    t.string "symptom", limit: 40
    t.string "proof", limit: 20
    t.datetime "created_at", null: false
    t.string "grade", limit: 20
    t.jsonb "evidence"
    t.bigint "call_transcript_id"
    t.string "guess_version", limit: 40
    t.index ["call_transcript_id"], name: "index_diagnosis_outcomes_on_call_transcript_id"
    t.index ["install_id", "outcome_id"], name: "index_diagnosis_outcomes_on_install_id_and_outcome_id", unique: true
    t.index ["uploaded_at"], name: "index_diagnosis_outcomes_on_uploaded_at"
    t.check_constraint "days_to_result >= 0", name: "days_to_result_is_not_negative"
  end

  create_table "diagnostic_logs", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "batch_id", limit: 64, null: false
    t.string "app_version", limit: 40, null: false
    t.string "platform", limit: 20, null: false
    t.integer "dropped", null: false
    t.jsonb "lines", null: false
    t.integer "lines_withheld", null: false
    t.boolean "crashed", default: false, null: false
    t.datetime "first_at", null: false
    t.datetime "last_at", null: false
    t.datetime "uploaded_at", null: false
    t.index ["install_id", "batch_id"], name: "index_diagnostic_logs_on_install_id_and_batch_id", unique: true
    t.index ["uploaded_at"], name: "index_diagnostic_logs_on_uploaded_at"
    t.index ["uploaded_at"], name: "index_diagnostic_logs_on_uploaded_at_when_crashed", where: "crashed"
    t.check_constraint "dropped >= 0", name: "dropped_is_not_negative"
    t.check_constraint "lines_withheld >= 0", name: "lines_withheld_is_not_negative"
  end

  create_table "feedback_issue_deletions", force: :cascade do |t|
    t.integer "github_issue", null: false
    t.datetime "created_at", null: false
    t.index ["github_issue"], name: "index_feedback_issue_deletions_on_github_issue", unique: true
  end

  create_table "feedbacks", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "kind", limit: 20, null: false
    t.text "summary", null: false
    t.text "user_said", null: false
    t.jsonb "turn_marks"
    t.string "app_version", limit: 40, null: false
    t.string "platform", limit: 20, null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.integer "github_issue"
    t.uuid "report_id"
    t.index ["created_at"], name: "index_feedbacks_on_created_at"
    t.index ["install_id", "created_at"], name: "index_feedbacks_on_install_id_and_created_at"
    t.index ["install_id", "report_id"], name: "index_feedbacks_on_install_id_and_report_id", unique: true
    t.check_constraint "(kind::text = 'problem'::text) = (turn_marks IS NOT NULL)", name: "only_a_problem_has_turn_marks"
    t.check_constraint "kind::text = ANY (ARRAY['suggestion'::character varying, 'problem'::character varying]::text[])", name: "kind_is_known"
  end

  create_table "installs", id: :uuid, default: -> { "gen_random_uuid()" }, force: :cascade do |t|
    t.string "token_digest", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.uuid "user_id"
    t.string "sign_in_nonce_digest", limit: 64
    t.datetime "sign_in_nonce_expires_at"
    t.string "device", default: "phone", null: false
    t.index ["token_digest"], name: "index_installs_on_token_digest", unique: true
    t.index ["user_id"], name: "index_installs_on_user_id"
    t.check_constraint "(sign_in_nonce_digest IS NULL) = (sign_in_nonce_expires_at IS NULL)", name: "sign_in_nonce_is_whole"
    t.check_constraint "device::text = ANY (ARRAY['phone'::character varying, 'test_lab'::character varying, 'likely_test_lab'::character varying]::text[])", name: "device_is_known"
  end

  create_table "knowledge_lookup_hours", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.datetime "hour", null: false
    t.integer "lookups", default: 1, null: false
    t.index ["install_id", "hour"], name: "index_knowledge_lookup_hours_on_install_id_and_hour", unique: true
  end

  create_table "nhtsa_model_lists", force: :cascade do |t|
    t.string "make", limit: 64, null: false
    t.integer "model_year", null: false
    t.string "models", null: false, array: true
    t.datetime "fetched_at", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["make", "model_year"], name: "index_nhtsa_model_lists_on_make_and_model_year", unique: true
  end

  create_table "pack_complaint_counts", force: :cascade do |t|
    t.bigint "vehicle_knowledge_pack_id", null: false
    t.string "component", null: false
    t.integer "complaints", null: false
    t.integer "crashes", null: false
    t.integer "fires", null: false
    t.integer "injuries", null: false
    t.integer "deaths", null: false
    t.date "newest_filed_on", null: false
    t.index ["vehicle_knowledge_pack_id", "component"], name: "index_pack_complaint_counts_on_pack_and_component", unique: true
  end

  create_table "pack_recalls", force: :cascade do |t|
    t.bigint "vehicle_knowledge_pack_id", null: false
    t.string "campaign_number", null: false
    t.string "component", null: false
    t.text "summary", null: false
    t.text "consequence", null: false
    t.text "remedy", null: false
    t.date "reported_on", null: false
    t.boolean "park_it", null: false
    t.boolean "park_outside", null: false
    t.boolean "over_the_air", null: false
    t.string "filed_under", null: false, array: true
    t.index ["vehicle_knowledge_pack_id", "campaign_number"], name: "index_pack_recalls_on_pack_and_campaign", unique: true
  end

  create_table "push_registrations", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "token", limit: 4096, null: false
    t.string "platform", limit: 20, null: false
    t.string "time_zone", limit: 64, null: false
    t.string "app_version", limit: 32, null: false
    t.boolean "recall_alerts", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index "md5((token)::text)", name: "index_push_registrations_on_token", unique: true
    t.index ["install_id"], name: "index_push_registrations_on_install_id", unique: true
    t.check_constraint "platform::text = ANY (ARRAY['android'::character varying, 'ios'::character varying]::text[])", name: "push_platform_is_known"
  end

  create_table "push_sends", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "kind", limit: 20, null: false
    t.datetime "sent_at", null: false
    t.index ["install_id", "sent_at"], name: "index_push_sends_on_install_id_and_sent_at"
    t.index ["sent_at"], name: "index_push_sends_on_sent_at"
  end

  create_table "sync_keys", id: :uuid, default: -> { "gen_random_uuid()" }, force: :cascade do |t|
    t.uuid "user_id", null: false
    t.text "wrapped_key", null: false
    t.datetime "created_at", null: false
    t.index ["user_id"], name: "index_sync_keys_on_user_id", unique: true
  end

  create_table "synced_records", force: :cascade do |t|
    t.uuid "user_id", null: false
    t.string "store", limit: 10, null: false
    t.string "record_id", limit: 22, null: false
    t.bigint "number", null: false
    t.binary "sealed"
    t.datetime "updated_at", null: false
    t.index ["user_id", "store", "number"], name: "index_synced_records_on_user_id_and_store_and_number", unique: true
    t.index ["user_id", "store", "record_id"], name: "index_synced_records_on_user_id_and_store_and_record_id", unique: true
    t.check_constraint "number > 0", name: "number_is_positive"
    t.check_constraint "store::text = ANY (ARRAY['garage'::character varying, 'memory'::character varying]::text[])", name: "store_is_known"
  end

  create_table "tester_requests", force: :cascade do |t|
    t.text "name", null: false
    t.text "email", null: false
    t.string "phone", limit: 10, null: false
    t.string "car_make", limit: 40, null: false
    t.integer "car_year", null: false
    t.string "reason", limit: 20
    t.datetime "asked_at", null: false
    t.string "email_digest", limit: 64
    t.integer "asked_again", default: 0, null: false
    t.index ["asked_at"], name: "index_tester_requests_on_asked_at"
    t.index ["email"], name: "index_tester_requests_on_email", unique: true
    t.index ["email_digest"], name: "index_tester_requests_on_email_digest", unique: true
  end

  create_table "usage_turns", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "turn_id", limit: 100, null: false
    t.date "day", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.integer "requests", default: 1, null: false
    t.integer "charges", default: 1, null: false
    t.string "kind", limit: 10, default: "user", null: false
    t.index ["day"], name: "index_usage_turns_on_day"
    t.index ["install_id", "day"], name: "index_usage_turns_on_install_id_and_day"
    t.index ["install_id", "turn_id"], name: "index_usage_turns_on_install_id_and_turn_id", unique: true
  end

  create_table "users", id: :uuid, default: -> { "gen_random_uuid()" }, force: :cascade do |t|
    t.string "provider", limit: 20, null: false
    t.string "subject", limit: 255, null: false
    t.text "name"
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.text "sealed_apple_token"
    t.index ["provider", "subject"], name: "index_users_on_provider_and_subject", unique: true
    t.check_constraint "provider::text = ANY (ARRAY['google'::character varying, 'apple'::character varying]::text[])", name: "provider_is_known"
    t.check_constraint "subject::text <> ''::text", name: "subject_is_not_empty"
  end

  create_table "vehicle_knowledge_packs", force: :cascade do |t|
    t.string "make", limit: 64, null: false
    t.integer "model_year", null: false
    t.string "nhtsa_models", null: false, array: true
    t.integer "complaints_total", null: false
    t.datetime "fetched_at", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["make", "model_year", "nhtsa_models"], name: "index_vehicle_knowledge_packs_on_vehicle", unique: true
  end

  create_table "voice_key_days", primary_key: "day", id: :date, force: :cascade do |t|
    t.integer "minted", null: false
    t.check_constraint "minted > 0", name: "minted_is_positive"
  end

  create_table "voice_talks", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "call_id", limit: 100, null: false
    t.date "day", null: false
    t.integer "seconds", null: false
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["day"], name: "index_voice_talks_on_day"
    t.index ["install_id", "call_id", "day"], name: "index_voice_talks_on_install_id_and_call_id_and_day", unique: true
    t.index ["install_id", "day"], name: "index_voice_talks_on_install_id_and_day"
    t.check_constraint "seconds >= 0", name: "talk_is_not_negative"
  end

  create_table "watched_cars", force: :cascade do |t|
    t.uuid "install_id", null: false
    t.string "make", limit: 64, null: false
    t.string "model", limit: 64, null: false
    t.integer "model_year", null: false
    t.string "known_campaigns", default: [], null: false, array: true
    t.datetime "baselined_at"
    t.datetime "created_at", null: false
    t.datetime "updated_at", null: false
    t.index ["install_id", "make", "model", "model_year"], name: "index_watched_cars_on_install_and_car", unique: true
  end

  add_foreign_key "app_checks", "installs", on_delete: :cascade
  add_foreign_key "call_transcripts", "installs", on_delete: :cascade
  add_foreign_key "car_builds", "installs", on_delete: :cascade
  add_foreign_key "car_transfers", "installs", on_delete: :cascade
  add_foreign_key "consults", "installs", on_delete: :cascade
  add_foreign_key "diagnosis_outcomes", "call_transcripts", on_delete: :nullify
  add_foreign_key "diagnosis_outcomes", "installs", on_delete: :cascade
  add_foreign_key "diagnostic_logs", "installs", on_delete: :cascade
  add_foreign_key "feedbacks", "installs", on_delete: :cascade
  add_foreign_key "installs", "users"
  add_foreign_key "knowledge_lookup_hours", "installs", on_delete: :cascade
  add_foreign_key "pack_complaint_counts", "vehicle_knowledge_packs", on_delete: :cascade
  add_foreign_key "pack_recalls", "vehicle_knowledge_packs", on_delete: :cascade
  add_foreign_key "push_registrations", "installs", on_delete: :cascade
  add_foreign_key "push_sends", "installs", on_delete: :cascade
  add_foreign_key "sync_keys", "users", on_delete: :cascade
  add_foreign_key "synced_records", "users", on_delete: :cascade
  add_foreign_key "usage_turns", "installs", on_delete: :cascade
  add_foreign_key "voice_talks", "installs", on_delete: :cascade
  add_foreign_key "watched_cars", "installs", on_delete: :cascade
end
