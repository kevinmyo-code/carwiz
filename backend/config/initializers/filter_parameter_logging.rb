Rails.application.config.filter_parameters += [
  :passw, :email, :secret, :token, :authorization_code, :_key, :crypt, :salt, :certificate, :otp, :ssn, :cvv, :cvc, :_json, :vin, :car, :facts, :question, :codes, :symptom, :evidence, :answer, :summary, :user_said, :turn_marks, :turns, :nonce, :challenge, :attestation, /\Akey_id\z/, /\Acall_id\z/, /\Alog\z/, /\Alines\z/, /\Aname\z/, /\Asubject\z/, /\Arecords\z/, /\Asealed\z/, /\Asha256\z/, /\Aseal\z/, /\Aclaim\z/, /\Atalk\z/, /\Asaid\z/,
  ->(_key, value) { value.replace("[FILTERED]") if value.is_a?(String) && VinHash.in_text?(value) }
]
