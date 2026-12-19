class VoiceKeys
  VALID_FOR = 10.minutes
  SECRETS = %i[cartesia_api_key].freeze
  VERTEX_SECRETS = %i[google_token_minter_key vertex_project vertex_caller_service_account].freeze
  BEDROCK_SECRETS = %i[bedrock_token_access_key_id bedrock_token_secret_access_key].freeze

  Unavailable = Class.new(StandardError)
  Vertex = Data.define(:minter, :project, :region)
  Bedrock = Data.define(:minter, :region)

  def self.missing(config = Rails.configuration.x)
    no_brain = [ VERTEX_SECRETS, BEDROCK_SECRETS ].none? { blank(config, it).empty? }
    (blank(config, SECRETS) + (no_brain ? blank(config, VERTEX_SECRETS) : [])).map { it.to_s.upcase }
  end

  def self.blank(config, names) = names.select { config.public_send(it).blank? }

  def self.configured(config = Rails.configuration.x)
    return nil if missing(config).any?
    new(CartesiaAccessToken.new(config.cartesia_api_key, url: config.cartesia_url), vertex(config), bedrock(config), gemini_live(config, GeminiAllowlist::TRANSCRIBE_MODEL), gemini_live(config, GeminiAllowlist::VOICE_MODEL))
  end

  def self.vertex(config)
    return nil if blank(config, VERTEX_SECRETS).any?
    minter = VertexAccessToken.new(config.google_token_minter_key, caller: config.vertex_caller_service_account, oauth_url: config.google_oauth_url, iam_url: config.google_iam_url)
    Vertex.new(minter, config.vertex_project, config.vertex_region)
  end

  def self.bedrock(config)
    return nil if blank(config, BEDROCK_SECRETS).any?
    Bedrock.new(BedrockShortTermKey.new(access_key_id: config.bedrock_token_access_key_id, secret_access_key: config.bedrock_token_secret_access_key, region: config.bedrock_region), config.bedrock_region)
  end

  def self.gemini_live(config, model)
    return nil if blank(config, [ :gemini_api_key, *VERTEX_SECRETS ]).any?
    GeminiLiveToken.new(config.gemini_api_key, url: config.gemini_rest_url, model:)
  end

  def initialize(cartesia, vertex, bedrock, gemini_live, gemini_voice)
    @cartesia = cartesia
    @vertex = vertex
    @bedrock = bedrock
    @gemini_live = gemini_live
    @gemini_voice = gemini_voice
  end

  def mint
    {
      expires_in: VALID_FOR.to_i,
      cartesia: { token: @cartesia.mint(valid_for: VALID_FOR) },
      vertex: @vertex&.then { { token: it.minter.mint(valid_for: VALID_FOR), project: it.project, region: it.region } },
      bedrock: @bedrock&.then { { key: it.minter.mint(valid_for: VALID_FOR), region: it.region } },
      gemini_live: @gemini_live&.then { { token: it.mint(valid_for: VALID_FOR) } },
      gemini_voice: @gemini_voice&.then { { token: it.mint(valid_for: VALID_FOR) } }
    }.compact
  rescue CartesiaAccessToken::Refused, VertexAccessToken::Refused, GeminiLiveToken::Refused => e
    raise Unavailable, e.message
  end
end
