class SyncedRecord < ApplicationRecord
  belongs_to :user

  def for_phone = { id: record_id, sealed: sealed && [ sealed ].pack("m0") }
end
