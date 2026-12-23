class ColumnSeal < ActiveRecord::Encryption::Encryptor
  PURPOSE = "sealed_columns"
  BASE64 = "[A-Za-z0-9+/]*={0,2}"
  NONCE = "[A-Za-z0-9+/]{16}"
  TAG = "[A-Za-z0-9+/]{22}=="
  EXTRA = %("[a-z]": ?(?:"#{BASE64}"|true))
  AS_WRITTEN = %(\\{"p":"#{BASE64}","h":\\{"iv":"#{NONCE}","at":"#{TAG}"(?:,#{EXTRA})*\\}\\})
  AS_JSONB_GIVES_IT_BACK = %(\\{"h": \\{(?:#{EXTRA}, )*"at": "#{TAG}", "iv": "#{NONCE}"\\}, "p": "#{BASE64}"\\})
  SHAPE = "(?:#{AS_WRITTEN}|#{AS_JSONB_GIVES_IT_BACK})"
  SEALED = /\A#{SHAPE}\z/

  module Keys
    module_function

    def encryption_key = provider.encryption_key

    def decryption_keys(message) = provider.decryption_keys(message)

    def provider = ActiveRecord::Encryption::KeyProvider.new(secrets.map { ActiveRecord::Encryption::Key.new(it) })

    def secrets = [ Rails.application.key_generator.generate_key(PURPOSE, 32) ]
  end

  def self.plain_condition(type, column)
    type == :jsonb ? "jsonb_typeof(#{column}) <> 'object'" : "#{column} !~ '^#{SHAPE}$'"
  end

  def encrypt(text, **)
    raise ArgumentError, "the text holds a null byte or is not valid UTF-8" unless text.valid_encoding? && text.exclude?("\0")
    Rails.configuration.x.second_lock_on || encrypted?(text) ? super : text
  end

  def decrypt(text, **) = encrypted?(text) ? super : text

  def encrypted?(text) = SEALED.match?(text)
end
