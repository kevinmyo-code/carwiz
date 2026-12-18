class VoiceTalk < ApplicationRecord
  LONGEST_S = 1.day.to_i

  belongs_to :install
end
