class AddDeviceToInstalls < ActiveRecord::Migration[8.1]
  def up
    add_column :installs, :device, :string, null: false, default: "phone"
    add_check_constraint :installs, "device IN ('phone', 'test_lab', 'likely_test_lab')", name: "device_is_known"
    execute <<~SQL
      UPDATE installs SET device = 'likely_test_lab'
      WHERE NOT EXISTS (SELECT 1 FROM usage_turns u WHERE u.install_id = installs.id AND u.day > installs.created_at::date)
        AND NOT EXISTS (SELECT 1 FROM voice_talks v WHERE v.install_id = installs.id AND v.day > installs.created_at::date)
        AND NOT EXISTS (SELECT 1 FROM consults c WHERE c.install_id = installs.id AND c.day > installs.created_at::date)
    SQL
  end

  def down
    remove_check_constraint :installs, name: "device_is_known"
    remove_column :installs, :device
  end
end
