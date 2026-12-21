class FeedbackIssueDeletion < ApplicationRecord
  def self.queue(numbers)
    return if numbers.empty?
    now = Time.current
    insert_all(numbers.map { { github_issue: it, created_at: now } }, unique_by: :github_issue)
  end
end
