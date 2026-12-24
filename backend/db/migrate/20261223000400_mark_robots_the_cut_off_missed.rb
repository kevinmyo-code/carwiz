class MarkRobotsTheCutOffMissed < ActiveRecord::Migration[8.1]
  LAST_MARKING_ENDED = "2026-12-23 06:54"
  NOBODY_INVITED_BEFORE = "2026-12-23 19:30"

  def up
    execute <<~SQL
      UPDATE installs SET device = 'likely_test_lab'
      WHERE device = 'phone'
        AND created_at >= '#{LAST_MARKING_ENDED}' AND created_at < '#{NOBODY_INVITED_BEFORE}'
        AND NOT EXISTS (SELECT 1 FROM app_checks a WHERE a.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM usage_turns u WHERE u.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM voice_talks v WHERE v.install_id = installs.id)
        AND NOT EXISTS (SELECT 1 FROM consults c WHERE c.install_id = installs.id)
    SQL
  end
end
