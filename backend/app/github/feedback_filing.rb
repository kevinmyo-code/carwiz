module FeedbackFiling
  BATCH = 100

  module_function

  def file(feedback, issues = GithubIssues.configured)
    return Rails.logger.info("feedback_issue skipped why=not_configured feedback_id=#{feedback.id}") unless issues
    file_with(feedback, issues)
  end

  def file_unfiled(issues = GithubIssues.configured)
    return Rails.logger.info("feedback_issue skipped why=not_configured unfiled=#{Feedback.unfiled.count}") unless issues
    Feedback.unfiled.order(:id).limit(BATCH).each { break unless file_with(it, issues) }
  end

  def file_with(feedback, issues)
    feedback.with_lock do
      next true if feedback.github_issue
      feedback.update!(github_issue: issues.open(FeedbackIssue.for(feedback)))
      Rails.logger.info("feedback_issue filed feedback_id=#{feedback.id} issue=#{feedback.github_issue}")
      true
    end
  rescue GithubIssues::Refused => e
    Rails.logger.warn("feedback_issue failed feedback_id=#{feedback.id} why=#{e.message.inspect}")
    !e.is_a?(GithubIssues::Unavailable)
  rescue ActiveRecord::RecordNotFound
    Rails.logger.info("feedback_issue skipped why=deleted feedback_id=#{feedback.id}")
    true
  end
end
