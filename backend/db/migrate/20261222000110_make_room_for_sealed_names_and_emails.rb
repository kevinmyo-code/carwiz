class MakeRoomForSealedNamesAndEmails < ActiveRecord::Migration[8.1]
  LIMITS = [ [ :users, :name, 80 ], [ :tester_requests, :name, 80 ], [ :tester_requests, :email, 254 ] ].freeze

  def up = LIMITS.each { |table, column, _| change_column table, column, :text }

  def down = LIMITS.each { |table, column, limit| change_column table, column, :string, limit: }
end
