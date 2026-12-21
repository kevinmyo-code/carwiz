Rails.application.routes.draw do
  get "up" => "rails/health#show", as: :rails_health_check

  get "app_versions/:platform" => "app_versions#show", constraints: { platform: /android|ios/ }
  post "installs" => "installs#create"
  get "install" => "installs#show"
  delete "install" => "installs#destroy"
  post "sign_in/nonce" => "sign_in_nonces#create"
  post "sign_in" => "sign_ins#create"
  delete "sign_in" => "sign_ins#destroy"
  get "profile" => "profiles#show"
  patch "profile" => "profiles#update"
  delete "account" => "accounts#destroy"
  post "sync/key" => "sync_keys#create"
  get "sync/:store" => "synced_records#index", constraints: { store: Regexp.union(ChangeLine::STORES) }
  post "sync/:store" => "synced_records#create", constraints: { store: Regexp.union(ChangeLine::STORES) }
  post "usage/turns" => "usage_turns#create"
  get "vehicle_knowledge" => "vehicle_knowledge#show"
  post "consults" => "consults#create"
  post "feedback" => "feedbacks#create"
  get "feedback" => "feedback_reads#index"
  post "call_transcripts" => "call_transcripts#create"
  delete "call_transcripts" => "call_transcripts#destroy_all"
  delete "call_transcripts/:call_id" => "call_transcripts#destroy", constraints: { call_id: %r{[^/]+} }
  get "call_transcripts" => "call_transcript_reads#index"
  get "call_transcripts/:id" => "call_transcript_reads#show"
  post "diagnostic_logs" => "diagnostic_logs#create"
  delete "diagnostic_logs" => "diagnostic_logs#destroy_all"
  get "diagnostic_logs" => "diagnostic_log_reads#index"
  get "diagnostic_logs/:id" => "diagnostic_log_reads#show"
  post "diagnosis_outcomes" => "diagnosis_outcomes#create"
  get "diagnosis_outcomes" => "diagnosis_outcome_reads#index"
  post "voice_tokens" => "voice_tokens#create"
  post "voice_talk" => "voice_talks#create"
  get "admin" => "admin_dashboard#show"
  get "admin/metrics" => "admin_metrics#show"
  get "admin/bills" => "admin_bills#show"
end
