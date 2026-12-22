class AddRatingToCallTranscripts < ActiveRecord::Migration[8.1]
  def change
    add_column :call_transcripts, :rating, :string, limit: 20
    add_column :call_transcripts, :rating_why, :string, limit: 40
  end
end
