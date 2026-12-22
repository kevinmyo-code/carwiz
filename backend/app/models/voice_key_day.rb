class VoiceKeyDay < ApplicationRecord
  include DayTally

  COUNTED = :minted
  LIMIT = 500
end
