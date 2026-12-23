class VoiceKeys
  VALID_FOR = 10.minutes
  SECRETS = %i[cartesia_api_key bedrock_token_access_key_id bedrock_token_secret_access_key].freeze

  Unavailable = Class.new(StandardError)

  def self.missing(config = Rails.configuration.x) = SECRETS.select { config.public_send(it).blank? }.map { it.to_s.upcase }

  def self.configured(config = Rails.configuration.x)
    return nil if missing(config).any?
    cartesia = CartesiaAccessToken.new(config.cartesia_api_key, url: config.cartesia_url)
    bedrock = BedrockShortTermKey.new(access_key_id: config.bedrock_token_access_key_id, secret_access_key: config.bedrock_token_secret_access_key, region: config.bedrock_region)
    anthropic = config.anthropic_phone_sign_in && AnthropicAccessToken.new(config.anthropic_phone_sign_in, url: config.anthropic_url)
    new(cartesia, bedrock, config.bedrock_region, anthropic)
  end

  def initialize(cartesia, bedrock, bedrock_region, anthropic)
    @cartesia = cartesia
    @bedrock = bedrock
    @bedrock_region = bedrock_region
    @anthropic = anthropic
  end

  def mint
    anthropic = ask_anthropic if @anthropic
    {
      expires_in: VALID_FOR.to_i,
      cartesia: { token: @cartesia.mint(valid_for: VALID_FOR) },
      bedrock: { key: @bedrock.mint(valid_for: VALID_FOR), region: @bedrock_region },
      **(anthropic ? answer_of(anthropic) : {})
    }
  rescue CartesiaAccessToken::Refused => e
    raise Unavailable, e.message
  end

  private

  def ask_anthropic
    Thread.new do
      Thread.current.report_on_exception = false
      @anthropic.mint(valid_for: VALID_FOR)
    end
  end

  def answer_of(anthropic)
    { anthropic: { token: anthropic.value } }
  rescue AnthropicAccessToken::Refused => e
    without_anthropic(e.message)
  rescue StandardError => e
    without_anthropic(e.class.name)
  end

  def without_anthropic(why)
    Rails.logger.warn("anthropic_token outcome=refused why=#{why.inspect}")
    {}
  end
end
