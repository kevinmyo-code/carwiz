require "test_helper"

class RecallWatchTest < ActiveSupport::TestCase
  Recall = Data.define(:campaign_number, :component, :reported_on)
  Pack = Data.define(:recalls)

  class FakeLookup
    attr_accessor :recalls

    def initialize = @recalls = []
    def call(**) = VehicleKnowledgeLookup::Found.new(match: nil, pack: Pack.new(recalls))
  end

  class FakeSender
    attr_reader :sent
    attr_accessor :answer

    def initialize = (@sent = []) && (@answer = :sent)

    def deliver(token, message)
      raise FcmSender::Unavailable, "down" if answer == :down
      sent << [ token, message ]
      answer
    end
  end

  NOON_CHICAGO = Time.utc(2026, 12, 21, 18)
  OLD = Recall.new("15V001000", "AIR BAGS", Date.new(2015, 3, 1))
  FUEL = Recall.new("26V900000", "FUEL SYSTEM, GASOLINE", Date.new(2026, 12, 20))
  BRAKES = Recall.new("26V900001", "SERVICE BRAKES", Date.new(2026, 12, 19))

  setup do
    @install = Install.register.first
    @install.register_push({ "token" => "fcm-1", "platform" => "android", "time_zone" => "America/Chicago", "app_version" => "0.6.0", "recall_alerts" => true }, [ { make: "Ford", model: "F-150", model_year: 2015 } ])
    @lookup = FakeLookup.new
    @sender = FakeSender.new
    @lookup.recalls = [ OLD ]
    watch(NOON_CHICAGO - 1.day)
  end

  def watch(now = NOON_CHICAGO) = RecallWatch.run_once(@sender, @lookup, now:)

  test "the first look at a car learns its recalls without a push" do
    assert_empty @sender.sent
    assert_equal [ "15V001000" ], WatchedCar.sole.known_campaigns
  end

  test "a new recall sends one push to that car's phone and is not sent twice" do
    @lookup.recalls = [ OLD, FUEL ]

    watch
    watch(NOON_CHICAGO + 1.day)

    token, message = @sender.sent.sole
    assert_equal "fcm-1", token
    assert_equal "Recall for your 2015 Ford F-150", message.dig(:notification, :title)
    assert_equal "New safety recall: Fuel system, gasoline. Tap to see what to do.", message.dig(:notification, :body)
    assert_equal({ kind: "recall", make: "Ford", model: "F-150", model_year: "2015" }, message[:data])
    assert_equal "recalls", message.dig(:android, :notification, :channel_id)
  end

  test "two new recalls become one push naming the newest" do
    @lookup.recalls = [ OLD, BRAKES, FUEL ]

    watch

    assert_equal "New safety recall: Fuel system, gasoline and 1 more. Tap to see what to do.", @sender.sent.sole.last.dig(:notification, :body)
  end

  test "a recall found at night waits for the morning" do
    @lookup.recalls = [ OLD, FUEL ]

    watch(Time.utc(2026, 12, 22, 4))
    assert_empty @sender.sent

    watch(Time.utc(2026, 12, 22, 14))
    assert_equal 1, @sender.sent.size
  end

  test "a second push on the same local day waits for the next day" do
    @lookup.recalls = [ OLD, FUEL ]
    watch
    @lookup.recalls = [ OLD, FUEL, BRAKES ]

    watch(NOON_CHICAGO + 2.hours)
    assert_equal 1, @sender.sent.size

    watch(NOON_CHICAGO + 1.day)
    assert_equal 2, @sender.sent.size
  end

  test "recall alerts turned off send nothing" do
    PushRegistration.sole.update!(recall_alerts: false)
    @lookup.recalls = [ OLD, FUEL ]

    watch

    assert_empty @sender.sent
  end

  test "a token FCM no longer knows is forgotten with its cars" do
    @sender.answer = :token_gone
    @lookup.recalls = [ OLD, FUEL ]

    watch

    assert_equal [ 0, 0 ], [ PushRegistration.count, WatchedCar.count ]
  end

  test "a failed send keeps the recall new so the next hour retries" do
    @sender.answer = :down
    @lookup.recalls = [ OLD, FUEL ]

    watch
    assert_equal [ "15V001000" ], WatchedCar.sole.known_campaigns

    @sender.answer = :sent
    watch(NOON_CHICAGO + 1.hour)
    assert_equal 1, @sender.sent.size
  end
end
