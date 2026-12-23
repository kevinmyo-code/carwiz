class MarkRobotsTheAppCheckMissed < ActiveRecord::Migration[8.1]
  APP_CHECK_WENT_LIVE = "2026-12-22 22:00"
  FIRST_SCREEN_BEGAN_TO_ASK = "2026-12-23 06:54"

  def up
    execute <<~SQL
      UPDATE installs SET device = 'likely_test_lab'
      WHERE device = 'phone'
        AND created_at >= '#{APP_CHECK_WENT_LIVE}' AND created_at < '#{FIRST_SCREEN_BEGAN_TO_ASK}'
        AND NOT EXISTS (SELECT 1 FROM app_checks a WHERE a.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM usage_turns u WHERE u.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM voice_talks v WHERE v.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM consults c WHERE c.install_id = installs.id)
    SQL
  end
end
