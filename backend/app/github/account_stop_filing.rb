module AccountStopFiling
  module_function

  def report(notice, issues = GithubIssues.configured)
    account = { service: notice.service, reason: notice.reason }
    return log(:info, "skipped", account, why: "not_configured") unless issues
    number = AccountStop.file_when_due(**account) { issues.open(notice.issue(at: Time.current)) }
    number ? log(:info, "filed", account, issue: number) : log(:info, "skipped", account, why: "already_filed")
  rescue GithubIssues::Refused => e
    log(:warn, "failed", account, why: e.message.inspect)
  rescue ActiveRecord::ActiveRecordError => e
    log(:error, "failed", account, why: e.class.name)
  end

  def log(level, outcome, account, **facts)
    Rails.logger.public_send(level, "account_stop #{outcome} #{{ **account, **facts }.map { |name, value| "#{name}=#{value}" }.join(" ")}")
  end
end
