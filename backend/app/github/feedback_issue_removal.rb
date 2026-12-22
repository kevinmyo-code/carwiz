module FeedbackIssueRemoval
  BATCH = 100

  module_function

  def remove_queued(issues = GithubIssues.configured)
    return Rails.logger.info("feedback_issue_delete skipped why=not_configured queued=#{FeedbackIssueDeletion.count}") unless issues
    FeedbackIssueDeletion.order(:id).limit(BATCH).each { break unless remove(it, issues) }
  end

  def remove(queued, issues)
    issues.delete(queued.github_issue)
    queued.destroy!
    Rails.logger.info("feedback_issue_delete deleted issue=#{queued.github_issue}")
    true
  rescue GithubIssues::Refused => e
    Rails.logger.warn("feedback_issue_delete failed issue=#{queued.github_issue} why=#{e.message.inspect}")
    !e.is_a?(GithubIssues::Unavailable)
  end
end
