module SurvivingRun
  def run(name)
    yield
  rescue SignalException, SystemExit
    raise
  rescue Exception => error
    Rails.logger.error("#{name} failed error=#{error.class}")
  end
end
