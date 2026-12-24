class AccountStopNotice < Data.define(:service, :reason, :title, :users_notice, :to_do)
  LABELS = %w[account-stop].freeze
  REPEATS = "This issue repeats once a day while calls still report the problem. Close it when the account works again."

  ANTHROPIC_CREDITS = new(
    service: "anthropic",
    reason: "credits",
    title: "Otto's Anthropic account is out of credits or at its spend limit",
    users_notice: "Calls still work, because Claude Haiku 4.5 on Amazon Bedrock answers them. If the workspace for deeper looks is the one that stopped, Otto says that a deeper look did not work.",
    to_do: "Check the spend limits of the organization and of both workspaces, the one for calls and the one for deeper looks, at https://platform.claude.com/spending/spend-limits. If no limit is reached, buy credits in the Claude Console at https://platform.claude.com."
  )

  BEDROCK_DOWN = "Otto takes no notes after a call. When Anthropic is away too, he says \"Sorry, I can't talk right now\" and hangs up."

  ALL = [
    new(
      service: "cartesia",
      reason: "credits",
      title: "Otto's Cartesia account is out of credits",
      users_notice: "Every call ends at once. Otto says \"Sorry, I can't talk right now\" and hangs up.",
      to_do: "Top up or change the plan at https://play.cartesia.ai/settings/subscription."
    ),
    new(
      service: "bedrock",
      reason: "credits",
      title: "Otto's AWS account can't pay for Amazon Bedrock",
      users_notice: BEDROCK_DOWN,
      to_do: "Check the credits and the payment method at https://console.aws.amazon.com/billing/. If the Free plan's credits ran out, upgrade at https://console.aws.amazon.com/billing/home?#/freetier/upgrade, because Otto's server runs on the same account."
    ),
    new(
      service: "bedrock",
      reason: "quota",
      title: "Otto is over its Amazon Bedrock quota",
      users_notice: BEDROCK_DOWN,
      to_do: "Check the quotas of Claude Haiku 4.5, and ask for higher ones, at https://us-east-2.console.aws.amazon.com/servicequotas/home/services/bedrock/quotas."
    ),
    new(
      service: "bedrock",
      reason: "access",
      title: "Amazon Bedrock refuses Otto's key",
      users_notice: BEDROCK_DOWN,
      to_do: "Check that Claude Haiku 4.5 is available in us-east-2 and that the key may call it. The steps are at https://github.com/kevinmyo-code/carwiz/blob/dev/docs/direct-voice.md#amazon-bedrock."
    ),
    ANTHROPIC_CREDITS
  ].freeze

  def self.asked_for(body) = ALL.find { { "service" => it.service, "reason" => it.reason } == body }

  def issue(at:)
    GithubIssue.new(title:, body: body(at), labels: LABELS)
  end

  private

  def body(at)
    [
      "**What users notice**", users_notice,
      "**What to do**", "A phone or Otto's server reported this at #{at.utc.iso8601}. A report can be wrong, so check the account first.", to_do,
      REPEATS
    ].join("\n\n")
  end
end
