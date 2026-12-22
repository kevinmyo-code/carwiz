module DayTally
  extend ActiveSupport::Concern

  KEPT_FOR = CallTranscript::KEPT_FOR

  included do
    scope :expired, ->(now = Time.current) { where(day: ...(now - KEPT_FOR).to_date) }
  end

  class_methods do
    def used_on(day) = where(day:).pick(self::COUNTED).to_i

    def used_up?(day) = used_on(day) >= self::LIMIT

    def take(day, limit: self::LIMIT)
      limit.positive? && with_connection { it.exec_query(sanitize_sql([ take_sql, { day:, limit: } ]), "#{name} Take").rows.any? }
    end

    private

    def take_sql
      count = self::COUNTED
      <<~SQL.squish
        INSERT INTO #{table_name} (day, #{count}) VALUES (:day, 1)
        ON CONFLICT (day) DO UPDATE SET #{count} = #{table_name}.#{count} + 1 WHERE #{table_name}.#{count} < :limit
        RETURNING #{count}
      SQL
    end
  end
end
