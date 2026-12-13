module PumaErrorTitle
  private

  def title(options = {})
    env = options[:req]&.env || {}
    request = %( ("#{env[Puma::Const::REQUEST_METHOD]} #{env[Puma::Const::REQUEST_PATH] || env[Puma::Const::PATH_INFO]}")) if env[Puma::Const::REQUEST_METHOD]
    error = ": #{options[:error].class}" if options[:error]
    super(text: "#{options[:text]}#{request}#{error}")
  end
end
