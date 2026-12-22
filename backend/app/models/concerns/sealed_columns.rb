module SealedColumns
  extend ActiveSupport::Concern

  class_methods do
    def seals(*columns) = encrypts(*columns, encryptor: ColumnSeal.new, key_provider: ColumnSeal::Keys)
  end
end
