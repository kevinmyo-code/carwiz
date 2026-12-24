class AddSourcesToConsults < ActiveRecord::Migration[8.1]
  def change
    add_column :consults, :sources, :jsonb
  end
end
