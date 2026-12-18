class AddLogToCallTranscripts < ActiveRecord::Migration[8.1]
  def change
    add_column :call_transcripts, :log, :jsonb, null: false, default: []
    add_column :call_transcripts, :log_withheld, :integer, null: false, default: 0
    add_check_constraint :call_transcripts, "log_withheld >= 0", name: "log_withheld_is_not_negative"
  end
end
