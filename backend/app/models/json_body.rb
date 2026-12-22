module JsonBody
  def self.parse(raw)
    text = raw.dup.force_encoding(Encoding::UTF_8)
    return {} if text.empty?
    body = JSON.parse(text) if text.valid_encoding?
    body.is_a?(Hash) ? body : refuse
  rescue JSON::ParserError
    refuse
  end

  def self.refuse = raise(ActionController::BadRequest, "the body is not a JSON object in UTF-8", cause: nil)
end
