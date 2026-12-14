module CapturedLog
  def capture_log
    io = StringIO.new
    logger = ActiveSupport::TaggedLogging.logger(io)
    Rails.logger.broadcast_to(logger)
    yield io
    io.string
  ensure
    Rails.logger.stop_broadcasting_to(logger)
  end
end
