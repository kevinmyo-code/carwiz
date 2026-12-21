class BookCallTalkPerDay < ActiveRecord::Migration[8.1]
  def change
    remove_index :voice_talks, [ :install_id, :call_id ], unique: true, name: "index_voice_talks_on_install_id_and_call_id"
    add_index :voice_talks, [ :install_id, :call_id, :day ], unique: true, name: "index_voice_talks_on_install_id_and_call_id_and_day"
  end
end
