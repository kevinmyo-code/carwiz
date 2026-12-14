Rails.application.config.filter_parameters += [
  :passw, :email, :secret, :token, :_key, :crypt, :salt, :certificate, :otp, :ssn, :cvv, :cvc, :records, :_json, :vin, :car, :facts, :question, :codes, :answer, :summary, :user_said, :turn_marks, :turns,
  ->(_key, value) { value.replace("[FILTERED]") if value.is_a?(String) && VinHash.in_text?(value) }
]
