class AddCountsToCallTranscripts < ActiveRecord::Migration[8.1]
  def change
    add_column :call_transcripts, :turn_count, :integer
    add_column :call_transcripts, :log_lines, :integer
    add_column :call_transcripts, :tool_answer_count, :integer
  end
end
