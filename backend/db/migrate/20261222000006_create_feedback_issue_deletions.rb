class CreateFeedbackIssueDeletions < ActiveRecord::Migration[8.1]
  def change
    create_table :feedback_issue_deletions do |t|
      t.integer :github_issue, null: false
      t.datetime :created_at, null: false
      t.index :github_issue, unique: true
    end
  end
end
