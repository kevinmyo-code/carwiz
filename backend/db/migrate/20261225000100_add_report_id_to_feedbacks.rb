class AddReportIdToFeedbacks < ActiveRecord::Migration[8.1]
  def change
    add_column :feedbacks, :report_id, :uuid
    add_index :feedbacks, [ :install_id, :report_id ], unique: true
  end
end
