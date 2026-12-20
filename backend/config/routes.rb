Rails.application.routes.draw do
  get "up" => "rails/health#show", as: :rails_health_check

  post "installs" => "installs#create"
  get "install" => "installs#show"
  delete "install" => "installs#destroy"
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
  post "diagnosis_outcomes" => "diagnosis_outcomes#create"
  get "diagnosis_outcomes" => "diagnosis_outcome_reads#index"
  post "voice_tokens" => "voice_tokens#create"
  post "voice_talk" => "voice_talks#create"
  get "admin" => "admin_dashboard#show"
  get "admin/metrics" => "admin_metrics#show"
  get "admin/bills" => "admin_bills#show"
  mount GeminiRelay => "/gemini"
end
