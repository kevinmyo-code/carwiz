class CarBuildDay < ApplicationRecord
  include DayTally

  COUNTED = :started
  LIMIT = 20
end
