module FeedbackIssuesTarget
  REPO = %r{\A[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})/[A-Za-z0-9._-]{1,100}\z}

  Target = Data.define(:token, :repo)

  def self.parse(token, repo)
    return nil if token.blank? && repo.blank?
    raise ArgumentError, "FEEDBACK_ISSUES_TOKEN and FEEDBACK_ISSUES_REPO must be set together" if token.blank? || repo.blank?
    raise ArgumentError, "FEEDBACK_ISSUES_REPO must be owner/name, got #{repo.inspect}" unless REPO.match?(repo)
    Target.new(token:, repo:)
  end
end
