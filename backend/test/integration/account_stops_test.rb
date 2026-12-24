require "test_helper"

class AccountStopsTest < ActionDispatch::IntegrationTest
  include AppCheckFlow
  include CapturedLog

  TARGET = FeedbackIssuesTarget::Target.new(token: "test-issues-token", repo: "owner/reports")
  GITHUB_SETTINGS = %i[github_api_url feedback_issues].freeze
  KNOWN = [ %w[cartesia credits], %w[bedrock credits], %w[bedrock quota], %w[bedrock access], %w[anthropic credits] ].freeze

  setup do
    @kept_github = GITHUB_SETTINGS.index_with { settings.public_send(it) }
    @github = FakeVendor.new
    settings.github_api_url = @github.url
    settings.feedback_issues = TARGET
    @token = register
  end

  teardown do
    @kept_github.each { |name, value| settings.public_send("#{name}=", value) }
    @github.close
  end

  def report(service = "cartesia", reason = "credits", token: @token, **extra)
    post "/account_stops", params: { service:, reason:, **extra }.compact, headers: token ? bearer(token) : {}, as: :json
  end

  def github_opens(number) = @github.reply(201, { number: }.to_json)

  def github_fails(status = 502) = @github.reply(status, { message: "Server Error" }.to_json)

  def issues_asked_for = Array.new(@github.requests.size) { JSON.parse(@github.requests.pop.body) }

  test "a report opens one issue that says what users notice, what to do, and where to top up" do
    github_opens(7)

    log = travel_to(Time.utc(2026, 12, 24, 9, 30)) { capture_log { report } }

    assert_response :no_content
    assert_empty response.body
    request = @github.requests.pop
    assert_equal [ "/repos/owner/reports/issues", "Bearer test-issues-token" ], [ request.target, request.headers["authorization"] ]
    issue = JSON.parse(request.body)
    assert_equal [ "Otto's Cartesia account is out of credits", [ "account-stop" ] ], issue.values_at("title", "labels")
    [ "Every call ends at once.", "https://play.cartesia.ai/settings/subscription", "2026-12-24T09:30:00Z", "check the account first", "once a day" ].each { assert_includes issue["body"], it }
    assert_includes log, "account_stop filed service=cartesia reason=credits issue=7"
    assert_not_includes log, "test-issues-token"
  end

  test "the issue and the row hold nothing that points to the install" do
    github_opens(7)

    report

    install_id = Install.authenticate(@token).id
    body = issues_asked_for.sole["body"]
    [ install_id, @token, FeedbackIssue.install_ref(install_id) ].each { assert_not_includes body, it }
    assert_equal %w[filed_at id reason service], AccountStop.sole.attributes.keys.sort
  end

  test "each known kind of stop opens an issue of its own with a link" do
    KNOWN.each_with_index do |(service, reason), n|
      github_opens(n + 1)
      report(service, reason)
      assert_response :no_content
    end

    issues = issues_asked_for
    assert_equal KNOWN.size, issues.pluck("title").uniq.size
    issues.each { assert_match %r{https://}, it["body"] }
  end

  test "a stop reported again within 24 hours opens nothing, by any install, and one after that opens a new issue" do
    github_opens(1)
    github_opens(2)

    freeze_time do
      report
      travel 23.hours + 59.minutes
      report(token: register)
      assert_response :no_content
      assert_equal 1, issues_asked_for.size

      travel 1.minute
      report
    end

    assert_equal 1, issues_asked_for.size
  end

  test "when GitHub fails the phone still gets 204, and the next report tries again" do
    [ 401, 422, 502 ].each do |status|
      github_fails(status)

      log = capture_log { report }

      assert_response :no_content
      assert_nil AccountStop.sole.filed_at
      assert_match(/account_stop failed service=cartesia reason=credits why="github answered #{status}"/, log)
    end
    github_opens(3)

    report

    assert_equal 4, issues_asked_for.size
    assert_not_nil AccountStop.sole.filed_at
  end

  test "with no repository configured the phone gets 204 and the skip is logged" do
    settings.feedback_issues = nil

    log = capture_log { report }

    assert_response :no_content
    assert_includes log, "account_stop skipped service=cartesia reason=credits why=not_configured"
  end

  test "a body that is not exactly one known service and reason is refused" do
    report("cartesia", "quota")
    assert_response :bad_request
    report("otto", "app_check")
    assert_response :bad_request
    report("cartesia", nil)
    assert_response :bad_request
    report(note: "hello")
    assert_response :bad_request

    assert_equal [ 0, 0 ], [ AccountStop.count, @github.requests.size ]
  end

  test "a request without a known install token is refused" do
    report(token: nil)
    assert_response :unauthorized
    report(token: "unknown")
    assert_response :unauthorized
    assert_equal 0, @github.requests.size
  end

  test "an install that has not passed an enforced app check and a test device open nothing" do
    settings.app_check_enforced_from = Date.current
    report
    assert_equal [ 403, "app_check" ], [ response.status, response.parsed_body["why"] ]

    settings.app_check_enforced_from = nil
    post "/installs", params: { device: "test_lab" }, as: :json
    report(token: response.parsed_body["token"])
    assert_equal [ 403, "test_device" ], [ response.status, response.parsed_body["why"] ]

    assert_equal 0, @github.requests.size
  end
end
