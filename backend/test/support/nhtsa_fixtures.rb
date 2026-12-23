class NhtsaFixtures
  DIR = Rails.root.join("test/fixtures/files/nhtsa")
  PAGE_SIZE = 50
  CARS = [ %w[BMW M3 2011], %w[FORD F-150 2013], %w[BMW 330i 2004], [ "BMW", "3 Series", "2004" ], [ "FORD", "F-150 SuperCab", "2013" ], [ "Mercedes Benz", "C300", "2015" ] ].freeze
  COMPLAINTS_PATH = "complaints/complaintsByVehicle"
  KEPT_COMPLAINTS = 25
  PERSONAL_FIELDS = %w[summary vin].freeze

  class Recorder
    def initialize(transport) = @transport = transport

    def get(path, query, **)
      status, body = @transport.get(path, query, **)
      kept = { status:, body: NhtsaFixtures.trimmed(path, JSON.parse(body)) }
      File.write(DIR.join(NhtsaFixtures.file_name(path, query)), "#{JSON.pretty_generate(kept)}\n")
      [ status, body ]
    end
  end

  def self.file_name(path, query) = "#{"#{path}?#{URI.encode_www_form(query.sort)}".downcase.gsub(/[^a-z0-9]+/, '-')}.json"

  def self.trimmed(path, body)
    return body unless path == COMPLAINTS_PATH && body["results"].any?
    kept = body["results"].first(KEPT_COMPLAINTS).map { it.except(*PERSONAL_FIELDS) }
    body.merge("count" => kept.length, "results" => kept)
  end

  def self.record
    FileUtils.mkdir_p(DIR)
    api = NhtsaApi.new(Recorder.new(NhtsaTransport.new), page_size: PAGE_SIZE)
    VehicleScorecard.report(VehicleScorecard.new(api).rows(CARS), $stdout)
  end

  attr_reader :requests

  def initialize
    @requests = Thread::Queue.new
    @down = false
  end

  def api = NhtsaApi.new(self, page_size: PAGE_SIZE)

  def go_down = @down = true

  def come_back = @down = false

  def request_paths = Array.new(@requests.size) { @requests.pop.first }

  def get(path, query, **)
    @requests << [ path, query ]
    raise NhtsaApi::Unavailable, "NHTSA is down in this test" if @down
    recorded = JSON.parse(DIR.join(self.class.file_name(path, query)).read)
    [ recorded.fetch("status"), JSON.generate(recorded.fetch("body")) ]
  end
end
