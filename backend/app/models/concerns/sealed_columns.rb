module SealedColumns
  extend ActiveSupport::Concern

  class_methods do
    def seals(*columns) = encrypts(*columns, encryptor: ColumnSeal.new, key_provider: ColumnSeal::Keys)

    def holding_plain_text
      encrypted_attributes.map { |column| where(ColumnSeal.plain_condition(type_for_attribute(column).type, "#{quoted_table_name}.#{column}")) }.reduce(:or)
    end
  end

  def seal_plain_columns
    plain = self.class.encrypted_attributes.reject { self[it].nil? || encrypted_attribute?(it) }
    update_columns({ **kept_beside_the_seal, **plain.index_with { self[it] } }) if plain.any?
  end

  def kept_beside_the_seal = {}
end
