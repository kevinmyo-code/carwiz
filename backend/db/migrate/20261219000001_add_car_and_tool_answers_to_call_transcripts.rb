class AddCarAndToolAnswersToCallTranscripts < ActiveRecord::Migration[8.1]
  def change
    add_column :call_transcripts, :car, :jsonb
    add_column :call_transcripts, :tool_answers, :jsonb, null: false, default: []
    add_column :call_transcripts, :tool_answers_withheld, :integer, null: false, default: 0
    add_check_constraint :call_transcripts, "tool_answers_withheld >= 0", name: "tool_answers_withheld_is_not_negative"
  end
end
