module AdminRead
  extend ActiveSupport::Concern
  include AdminOnly

  BadPage = Class.new(StandardError)

  included do
    rescue_from BadPage do
      render json: { error: "since must be an ISO 8601 time, and after_id a whole number" }, status: :bad_request
    end
  end

  private

  def opened(dataset, rows:) = DataRead.record(dataset, rows:)

  def page(scope, at, size)
    since, after_id = page_start
    column = scope.arel_table[at]
    after = after_id ? scope.where(column.gt(since).or(column.eq(since).and(scope.arel_table[:id].gt(after_id)))) : scope.where(at => since..)
    rows = after.order(at, :id).limit(size).to_a
    opened(scope.table_name, rows: rows.size)
    rows
  end

  def next_page(rows, at, size)
    return nil if rows.size < size
    { since: rows.last.public_send(at).utc.iso8601(6), after_id: rows.last.id }
  end

  def page_start
    [ Time.iso8601(params.require(:since)), params[:after_id]&.then { Integer(it, 10) } ]
  rescue ArgumentError, TypeError, ActionController::ParameterMissing
    raise BadPage
  end
end
