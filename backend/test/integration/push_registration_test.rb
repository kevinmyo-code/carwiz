require "test_helper"

class PushRegistrationTest < ActionDispatch::IntegrationTest
  F150 = { make: "Ford", model: "F-150", model_year: 2015 }.freeze
  OUTLANDER = { make: "Mitsubishi", model: "Outlander", model_year: 2019 }.freeze

  include CapturedLog

  setup { @token = register }

  def body(**changes) = { token: "fcm-token-1", platform: "android", time_zone: "America/Chicago", app_version: "0.6.0", recall_alerts: true, cars: [ F150 ] }.merge(changes)

  def register_push(token = @token, **changes)
    put "/push_registration", params: body(**changes), headers: bearer(token), as: :json
  end

  def install(token = @token) = Install.authenticate(token)

  def watched(token = @token) = install(token).watched_cars.order(:make).map(&:car)

  test "a registration keeps the token, settings, and cars" do
    register_push(cars: [ F150, OUTLANDER ])

    assert_response :no_content
    registration = install.push_registration
    assert_equal [ "fcm-token-1", "android", "America/Chicago", "0.6.0", true ], registration.values_at(:token, :platform, :time_zone, :app_version, :recall_alerts)
    assert_equal [ F150, OUTLANDER ], watched
  end

  test "registering again replaces the settings and cars but keeps what a kept car already knows" do
    register_push(cars: [ F150, OUTLANDER ])
    install.watched_cars.find_by!(model: "F-150").update!(known_campaigns: [ "15V001000" ], baselined_at: Time.current)

    register_push(token: "fcm-token-2", recall_alerts: false, cars: [ F150 ])

    assert_response :no_content
    assert_equal [ "fcm-token-2", false ], install.push_registration.values_at(:token, :recall_alerts)
    assert_equal [ F150 ], watched
    assert_equal [ "15V001000" ], install.watched_cars.sole.known_campaigns
    assert_equal 1, PushRegistration.count
  end

  test "a token that moves to another install leaves the old install" do
    register_push
    other = register

    register_push(other)

    assert_nil install.push_registration
    assert_empty watched
    assert_equal "fcm-token-1", install(other).push_registration.token
  end

  test "bad input is refused with a reason and changes nothing" do
    register_push
    [
      { token: "" }, { token: "has space" }, { platform: "web" }, { time_zone: "Mars/Olympus" }, { app_version: "" },
      { recall_alerts: "yes" }, { cars: "Ford" }, { cars: [ F150 ] * 11 }, { cars: [ F150, "Ford" ] }
    ].each do |bad|
      register_push(**bad, cars: bad.fetch(:cars, [ OUTLANDER ]))
      assert_response :bad_request, bad.inspect
      assert response.parsed_body["error"].present?, bad.inspect
    end
    assert_equal [ F150 ], watched
  end

  test "a car that cannot be looked up is left out and logged, and the other cars are watched" do
    [
      { model_year: 1948 }, { model_year: 3015 }, { model_year: 2015.5 }, { model_year: [ 2015 ] }, { model_year: nil },
      { make: "" }, { model: "F\u0000150" }, { model: "Transit Connect XLT long wheelbase passenger wagon with the tow package" }
    ].each do |fields|
      log = capture_log { register_push(cars: [ F150.merge(fields), OUTLANDER ]) }

      assert_response :no_content, fields.inspect
      assert_equal [ OUTLANDER ], watched, fields.inspect
      assert_match(/push_registration car_skipped why="#{fields.keys.sole} must be/, log)
    end
  end

  test "deleting the registration drops the token and cars" do
    register_push

    delete "/push_registration", headers: bearer(@token)

    assert_response :no_content
    assert_nil install.push_registration
    assert_empty watched
  end

  test "deleting the install drops its push rows" do
    register_push
    id = install.id

    delete "/install", headers: bearer(@token)

    assert_equal [ 0, 0 ], [ PushRegistration.where(install_id: id).count, WatchedCar.where(install_id: id).count ]
  end

  test "an unknown install cannot register" do
    put "/push_registration", params: body, headers: bearer("not-a-token"), as: :json

    assert_response :unauthorized
    assert_equal 0, PushRegistration.count
  end
end
