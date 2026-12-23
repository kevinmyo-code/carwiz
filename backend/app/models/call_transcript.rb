class CallTranscript < ApplicationRecord
  include DayUploads
  include SealedColumns

  KEPT_FOR = 365.days
  DAILY_LIMIT = 50
  ALL_INSTALLS_DAILY_LIMIT = 2_000
  ALL_INSTALLS_DAILY_BYTES = 25.megabytes
  STORED_BYTES = "pg_column_size(turns) + pg_column_size(log) + pg_column_size(tool_answers) + pg_column_size(tools)"
  COUNTED = { turn_count: :turns, log_lines: :log, tool_answer_count: :tool_answers }.freeze
  STORED_COUNTS = COUNTED.map { |count, list| "COALESCE(#{count}, jsonb_array_length(#{list})) AS #{count}" }.freeze

  seals :turns, :log, :tool_answers

  belongs_to :install

  before_save { assign_attributes(counts) }

  scope :expired, ->(now = Time.current) { where(uploaded_at: ...(now - KEPT_FOR)).or(where(started_at: ...(now - KEPT_FOR))) }

  def counts = COUNTED.transform_values { public_send(it).size }

  def kept_beside_the_seal = counts
end
