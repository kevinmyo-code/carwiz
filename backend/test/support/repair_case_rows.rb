module RepairCaseRows
  CAR = { "year" => 2006, "make" => "BMW", "model" => "330i", "engine_liters" => 3.0, "fuel" => "Gasoline" }.freeze
  SENT = Time.utc(2027, 1, 5, 9)

  def keep_case(install = @phone ||= Install.register.first, sent: SENT, last_sent: sent, **fields)
    install.diagnosis_outcomes.create!({ outcome_id: SecureRandom.uuid, car: CAR, codes: [ "P0301" ], ranked: [ "ignition_coil", "spark_plugs" ], fixed: "ignition_coil",
      result: "confirmed", proof: "scan", days_to_result: 15, app_version: "0.9.0", platform: "android", created_at: sent, uploaded_at: last_sent }.merge(fields))
  end
end
