module GoogleApi
  Failure = Class.new(StandardError)
  Malformed = Class.new(Failure)
  Refused = Class.new(Failure)
  Busy = Class.new(Failure)
  Unreachable = Class.new(Failure)

  OPEN_TIMEOUT_S = 2
  READ_TIMEOUT_S = 5
  ERROR_WORD = /\A[A-Za-z_]{1,60}\z/

  module_function

  def post(call, uri, body, headers)
    status, answer = VendorHttp.post(uri, body, headers, open_timeout_s: OPEN_TIMEOUT_S, read_timeout_s: READ_TIMEOUT_S)
    return fields(answer) if status == 200
    log(call, status, error_word(answer))
    raise failure(status), "google answered #{status}"
  rescue VendorHttp::Down => e
    log(call, :none, e.message)
    raise Unreachable, "google did not answer"
  end

  def failure(status)
    case status
    when 400 then Malformed
    when 429 then Busy
    when 401..499 then Refused
    else Unreachable
    end
  end

  def fields(answer)
    parsed = JSON.parse(answer.to_s)
    raise Unreachable, "google answered with no JSON object" unless parsed.is_a?(Hash)
    parsed
  rescue JSON::ParserError
    raise Unreachable, "google answered with no JSON"
  end

  def error_word(answer)
    error = fields(answer)["error"]
    word = error.is_a?(Hash) ? error["status"] : error
    word if word.is_a?(String) && word.match?(ERROR_WORD)
  rescue Unreachable
    nil
  end

  def log(call, status, error) = Rails.logger.warn("app_check_google call=#{call} status=#{status} error=#{error || "unknown"}")
end
