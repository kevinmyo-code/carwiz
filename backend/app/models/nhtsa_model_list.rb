class NhtsaModelList < ApplicationRecord
  def self.store(make:, model_year:, models:)
    upsert({ make:, model_year:, models:, fetched_at: Time.current }, unique_by: %i[make model_year])
    find_by!(make:, model_year:)
  end
end
