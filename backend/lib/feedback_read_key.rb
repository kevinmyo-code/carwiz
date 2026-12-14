module FeedbackReadKey
  BYTES = 32

  def self.parse(value)
    return nil if value.blank?
    raise ArgumentError, "FEEDBACK_READ_KEY must be at least #{BYTES} bytes when set" if value.bytesize < BYTES
    value
  end
end
