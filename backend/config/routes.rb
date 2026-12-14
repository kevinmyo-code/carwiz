Rails.application.routes.draw do
  get "up" => "rails/health#show", as: :rails_health_check

  post "installs" => "installs#create"
  get "install" => "installs#show"
  delete "install" => "installs#destroy"
  post "usage/turns" => "usage_turns#create"
  post "turn_records" => "turn_records#create"
  get "vehicle_knowledge" => "vehicle_knowledge#show"
  post "consults" => "consults#create"
  post "feedback" => "feedbacks#create"
  get "feedback" => "feedback_reads#index"
  mount GeminiRelay => "/gemini"
end
