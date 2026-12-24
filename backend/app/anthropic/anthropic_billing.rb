module AnthropicBilling
  PAYMENT_REQUIRED = 402
  SPENT = /credit balance is too low|API usage limits/i
  SPEND_CAP = "enforced_spend_limit_reached"

  module_function

  def refused?(status, reply)
    error = reply["error"] if reply.is_a?(Hash)
    error = {} unless error.is_a?(Hash)
    case status
    when PAYMENT_REQUIRED then true
    when 400 then SPENT.match?(error["message"].to_s)
    when 429 then error["details"].is_a?(Hash) && error["details"]["error_code"] == SPEND_CAP
    else false
    end
  end
end
