require "test_helper"

class RequestBodyTest < ActionDispatch::IntegrationTest
  include CapturedLog

  TAKES_A_BODY = %w[/usage/turns /consults /feedback /call_transcripts /diagnostic_logs /diagnosis_outcomes /app_checks /voice_talk].freeze

  class CountedBody < StringIO
    def reads = @reads.to_i

    def read(...)
      @reads = reads + 1
      super
    end
  end

  def send_counted(method, path)
    body = CountedBody.new(%({"device":"phone"}))
    status, = Rails.application.call(Rack::MockRequest.env_for(path, method:, input: body, "CONTENT_TYPE" => "application/json"))
    { status:, reads: body.reads }
  end

  test "a request with no token is refused with its body unread" do
    TAKES_A_BODY.each { assert_equal({ status: 401, reads: 0 }, send_counted("POST", it), it) }
  end

  test "a sign-up past the hourly limit is refused with its body unread" do
    InstallsController::SIGN_UPS_PER_HOUR.times { assert_equal 201, send_counted("POST", "/installs").fetch(:status) }

    assert_equal({ status: 429, reads: 0 }, send_counted("POST", "/installs"))
  end

  test "a health check and an unknown path leave a body unread" do
    assert_equal({ status: 200, reads: 0 }, send_counted("GET", "/up"))
    assert_equal({ status: 404, reads: 0 }, send_counted("POST", "/nowhere"))
  end

  test "a body that is not a JSON object in UTF-8 is refused" do
    headers = bearer(register).merge("Content-Type" => "application/json")
    TAKES_A_BODY.product([ "{", "[]", %({"kind":"\xFF"}) ]).each do |path, body|
      post path, params: body.dup, headers: headers
      assert_response :bad_request, "#{path} #{body.inspect}"
    end
  end

  test "no log line holds any part of a body, sent well or badly" do
    headers = bearer(register).merge("Content-Type" => "application/json")
    log = capture_log do
      post "/voice_talk", params: { call_id: "call-sentinel-1", seconds: 987_654_321 }.to_json, headers: headers
      post "/voice_talk", params: { call_id: "call-sentinel-2" }.to_json.chop, headers: headers
      post "/feedback", params: { field: "sentinel" }.to_json, headers: headers
    end

    assert_includes log, "Processing by VoiceTalksController#create"
    [ "sentinel", "987654321" ].each { refute_includes log, it }
  end
end
