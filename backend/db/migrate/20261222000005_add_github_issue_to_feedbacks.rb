class AddGithubIssueToFeedbacks < ActiveRecord::Migration[8.1]
  def change
    add_column :feedbacks, :github_issue, :integer
  end
end
