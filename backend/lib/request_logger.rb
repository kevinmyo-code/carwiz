require "rails/rack/logger"

class RequestLogger < Rails::Rack::Logger
  private

  def started_request_message(request)
    sprintf('Started %s "%s" at %s', request.raw_request_method, request.filtered_path, Time.now)
  end
end
