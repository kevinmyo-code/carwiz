class NhtsaApi
  class Unavailable < StandardError; end

  PAGE_SIZE = 100
  NO_RESULTS_STATUS = 400
  NO_RESULTS_MESSAGE = "Results returned successfully"
  COMPONENT_SEPARATOR = /,(?! )/

  class << self
    attr_writer :shared

    def shared = @shared ||= new(NhtsaTransport.new)
  end

  def initialize(transport, page_size: PAGE_SIZE, deadline: nil)
    @transport = transport
    @page_size = page_size
    @deadline = deadline
  end

  def within(budget_s) = self.class.new(@transport, page_size: @page_size, deadline: NhtsaDeadline.after(budget_s))

  def models(make:, model_year:)
    (listed_models(make:, model_year:) + decoder_models(make:, model_year:)).uniq.sort
  end

  def recalls(make:, model:, model_year:)
    path = "recalls/recallsByVehicle"
    shaped(path) { json(path, make:, model:, modelYear: model_year).fetch("results").map { recall(it, model) } }
  end

  def complaints(make:, model:, model_year:)
    path = "complaints/complaintsByVehicle"
    shaped(path) { json(path, make:, model:, modelYear: model_year).fetch("results").map { complaint(it) } }
  end

  private

  def listed_models(make:, model_year:)
    listed = []
    shaped("vehicles/models") do
      loop do
        page = json("vehicles/models", make:, modelYear: model_year, max: @page_size, offset: listed.length)
        rows = page.fetch("results")
        listed.concat(rows.map { it.fetch("vehicleModel") })
        break if rows.empty? || listed.length >= page.fetch("meta").fetch("pagination").fetch("total")
      end
    end
    listed
  end

  def decoder_models(make:, model_year:)
    path = "api/vehicles/GetModelsForMakeYear/make/#{ERB::Util.url_encode(make)}/modelyear/#{model_year}"
    shaped(path) do
      rows = json(path, host: NhtsaTransport::DECODER_HOST, format: "json").fetch("Results")
      rows.select { ModelName.spaced(text(it, "Make_Name")) == make }.map { ModelName.spaced(text(it, "Model_Name")) }
    end
  end

  def shaped(path)
    yield
  rescue KeyError, TypeError, ArgumentError => error
    raise Unavailable, "NHTSA #{path} answered in an unknown shape: #{error.class}"
  end

  def json(path, host: NhtsaTransport::HOST, **query)
    wait_s = @deadline ? @deadline.left_s(path) : NhtsaTransport::READ_TIMEOUT_S
    status, body = @transport.get(path, query, host:, wait_s:)
    parsed = JSON.parse(body)
    return parsed if status == 200 || (status == NO_RESULTS_STATUS && empty_answer?(parsed))
    raise Unavailable, "NHTSA #{path} answered #{status}"
  rescue JSON::ParserError
    raise Unavailable, "NHTSA #{path} answered #{status} with no JSON"
  end

  def empty_answer?(parsed)
    parsed.is_a?(Hash) && parsed["results"] == [] && parsed.values_at("message", "Message").include?(NO_RESULTS_MESSAGE)
  end

  def recall(row, model)
    NhtsaRecall.new(
      campaign_number: text(row, "NHTSACampaignNumber"),
      component: text(row, "Component"),
      summary: text(row, "Summary"),
      consequence: text(row, "Consequence"),
      remedy: text(row, "Remedy"),
      reported_on: Date.strptime(text(row, "ReportReceivedDate"), "%d/%m/%Y"),
      park_it: row.fetch("parkIt", false) == true,
      park_outside: row.fetch("parkOutSide", false) == true,
      over_the_air: row.fetch("overTheAirUpdate", false) == true,
      filed_under: [ model ]
    )
  end

  def complaint(row)
    NhtsaComplaint.new(
      odi_number: Integer(row.fetch("odiNumber")),
      components: text(row, "components").split(COMPONENT_SEPARATOR).map(&:strip),
      filed_on: Date.strptime(text(row, "dateComplaintFiled"), "%m/%d/%Y"),
      crash: row.fetch("crash") == true,
      fire: row.fetch("fire") == true,
      injuries: Integer(row.fetch("numberOfInjuries")),
      deaths: Integer(row.fetch("numberOfDeaths"))
    )
  end

  def text(row, key)
    value = row.fetch(key)
    raise TypeError, "#{key} is not text" unless value.is_a?(String)
    value
  end
end
