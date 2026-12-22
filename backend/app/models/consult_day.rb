class ConsultDay < ApplicationRecord
  include DayTally

  COUNTED = :sent
  LIMIT = 100

  def self.give_back(day) = where(day:, sent: 1..).update_all("sent = sent - 1")
end
