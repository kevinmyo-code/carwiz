class UsageTurn < ApplicationRecord
  ID_LIMIT = 100

  belongs_to :install
end
