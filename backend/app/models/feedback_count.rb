FeedbackCount = Data.define(:feedback, :used, :limit) do
  def kept = !feedback.nil?
end
