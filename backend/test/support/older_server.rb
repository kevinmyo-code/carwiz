module OlderServer
  module_function

  def takes_tester_request(name: "Sam Lee", email: "sam@example.com", car_make: "Honda", asked_at: Time.current)
    run(<<~SQL, name:, email:, car_make:, asked_at:)
      INSERT INTO tester_requests (name, email, phone, car_make, car_year, reason, asked_at) VALUES (:name, :email, 'Android', :car_make, 2009, NULL, :asked_at)
      ON CONFLICT (email) DO UPDATE SET name = excluded.name, phone = excluded.phone, car_make = excluded.car_make, car_year = excluded.car_year, reason = excluded.reason, asked_at = excluded.asked_at
    SQL
  end

  def keeps_transcript(install, call_id: "older", turns: [], log: [], tool_answers: [], at: Time.current)
    run(<<~SQL, install_id: install.id, call_id:, turns: turns.to_json, log: log.to_json, tool_answers: tool_answers.to_json, at:)
      INSERT INTO call_transcripts (install_id, call_id, turns, turns_withheld, log, tool_answers, tools, started_at, length_ms, app_version, platform, uploaded_at)
      VALUES (:install_id, :call_id, :turns, 0, :log, :tool_answers, '[]', :at, 60000, '0.4.1', 'android', :at)
      RETURNING id
    SQL
  end

  def run(sql, **values)
    ApplicationRecord.with_connection { it.select_value(ApplicationRecord.sanitize_sql([ sql, values ])) }
  end
end
