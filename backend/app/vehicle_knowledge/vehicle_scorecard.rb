class VehicleScorecard
  Row = Data.define(:make, :model, :model_year, :match, :pack, :error)

  def self.cars(path) = File.readlines(path, chomp: true).drop(1).map { it.split(",", 3) }

  def self.report(rows, io)
    rows.each { io.puts(line(it)) }
    matched = rows.count { it.match && !it.match.none? }
    io.puts("matched #{matched} of #{rows.length} (#{(100.0 * matched / rows.length).round}%)")
    rows.group_by { it.match&.kind || :error }.each { |kind, group| io.puts("#{kind}: #{group.length}") }
  end

  def self.line(row)
    car = "#{row.model_year} #{row.make} #{row.model}".ljust(32)
    return "#{car} error  #{row.error}" if row.error
    return "#{car} none" if row.match.none?
    "#{car} #{row.match.kind.to_s.ljust(10)} recalls=#{row.pack.recalls.length} complaints=#{row.pack.complaints_total} as #{row.match.nhtsa_models.join(' | ')}"
  end

  def initialize(api)
    @api = api
    @lists = {}
  end

  def rows(cars) = cars.map { row(*it) }

  private

  def row(make, model, model_year)
    make = VehicleAliases.make(make)
    model_year = Integer(model_year)
    match = ModelMatcher.match(make:, model:, listed: listed(make, model_year))
    pack = NhtsaPack.fetch(@api, make:, model_year:, nhtsa_models: match.nhtsa_models) unless match.none?
    Row.new(make:, model:, model_year:, match:, pack:, error: nil)
  rescue NhtsaApi::Unavailable => error
    Row.new(make:, model:, model_year:, match: nil, pack: nil, error: error.message)
  end

  def listed(make, model_year) = @lists[[ make, model_year ]] ||= @api.models(make:, model_year:)
end
