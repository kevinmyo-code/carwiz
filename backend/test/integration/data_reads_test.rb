require "test_helper"

class DataReadsTest < ActionDispatch::IntegrationTest
  KEY = "test-admin-key-0123456789abcdef".freeze
  SETTINGS = %i[feedback_read_key cartesia_admin_api_key aws_cost_access_key_id aws_cost_secret_access_key].freeze
  COUNTS_ONLY = %w[admin_metrics#show admin_bills#show].freeze
  SHOWS_BOTH_CASES = "repair_cases#index".freeze
  ERRORS_AS_IN_PRODUCTION = { "action_dispatch.show_exceptions" => :all, "action_dispatch.show_detailed_exceptions" => false }.freeze

  setup do
    @kept = SETTINGS.index_with { Rails.configuration.x.public_send(it) }
    SETTINGS.each { Rails.configuration.x.public_send("#{it}=", nil) }
    Rails.configuration.x.feedback_read_key = KEY
    travel_to Time.utc(2027, 3, 1, 15)
    keep_one_row_of_each_dataset
  end

  teardown { @kept.each { |name, value| Rails.configuration.x.public_send("#{name}=", value) } }

  def keep_one_row_of_each_dataset
    install = Install.register.first
    phone = { id: 1, app_version: "0.9.0", platform: "android" }
    install.feedbacks.create!(**phone, kind: "suggestion", summary: "Show fuel economy.", user_said: "Show fuel economy.")
    install.call_transcripts.create!(**phone, call_id: "1", turns: [], turns_withheld: 0, tools: [], started_at: Time.current, length_ms: 1_000, uploaded_at: Time.current)
    install.diagnostic_logs.create!(**phone, batch_id: "batch-0001", dropped: 0, lines: [], lines_withheld: 0, first_at: Time.current, last_at: Time.current, uploaded_at: Time.current)
    open_case = { outcome_id: SecureRandom.uuid, car: {}, codes: [ "P0301" ], ranked: [ "ignition_coil" ], result: "open", uploaded_at: Time.current, **phone.except(:id) }
    wrong_guess = open_case.merge(outcome_id: SecureRandom.uuid, result: "failed", fixed: "ignition_coil", proof: "scan", days_to_result: 15)
    install.diagnosis_outcomes.create!([ open_case, wrong_guess ])
    TesterRequest.create!(id: 1, name: "Sam Lee", email: "sam@example.com", phone: "Android", car_make: "Honda", car_year: 2009, asked_at: Time.current)
  end

  def admin_routes
    Rails.application.routes.routes.filter_map do |route|
      controller, action = route.defaults.values_at(:controller, :action)
      next unless controller && route.verb.include?("GET") && "#{controller}_controller".camelize.constantize.include?(AdminOnly)
      [ "#{controller}##{action}", Rails.application.routes.path_for(controller:, action:, **route.required_parts.index_with(1)) ]
    end
  end

  def routes_to_people = admin_routes.reject { |action, _| COUNTS_ONLY.include?(action) }

  def visit(path, key: KEY, **params)
    get path, params: { since: "2026-12-01T00:00:00Z", use: "score_by_code", **params }, headers: { "X-Otto-Admin-Key" => key }.compact
  end

  def with_errors_as_in_production
    settings = Rails.application.env_config
    kept = settings.slice(*ERRORS_AS_IN_PRODUCTION.keys)
    settings.merge!(ERRORS_AS_IN_PRODUCTION)
    yield
  ensure
    settings.merge!(kept)
  end

  def recorded = DataRead.order(:dataset, :hour).pluck(:dataset, :reads, :rows)

  test "every admin route that shows people's data records the read" do
    assert_empty COUNTS_ONLY - admin_routes.map(&:first), "COUNTS_ONLY names a route that is not there"
    routes_to_people.each do |action, path|
      DataRead.delete_all
      visit path

      assert_response :ok, "#{action} must show a row here. Keep a row with the id 1 for it in keep_one_row_of_each_dataset"
      assert_equal [ [ 1, action == SHOWS_BOTH_CASES ? 2 : 1 ] ], DataRead.pluck(:reads, :rows),
        "#{action} showed people's data and did not record that, or recorded the wrong number of rows. Read it with `page`, or call `opened` before the answer. If it shows only counts, name it in COUNTS_ONLY"
    end
  end

  test "each page is a read of its own dataset, with the rows on that page" do
    feedback = Feedback.sole.attributes
    Feedback.insert_all!(Array.new(FeedbackReadsController::PAGE) { |n| feedback.merge("id" => n + 2) })

    visit "/feedback"
    assert_equal [ [ "feedbacks", 1, 500 ] ], recorded

    visit "/feedback", **response.parsed_body.fetch("next").symbolize_keys
    assert_equal [ [ "feedbacks", 2, 501 ] ], recorded
  end

  test "a read that cannot be recorded is not served" do
    DataRead.lease_connection.add_check_constraint(:data_reads, "false", name: "takes_no_read")
    routes_to_people.each do |action, path|
      DataRead.transaction(requires_new: true) do
        with_errors_as_in_production { visit path }
        raise ActiveRecord::Rollback
      end

      assert_response :internal_server_error, action
      assert_empty response.body, action
    end
  end

  test "a refused key records nothing" do
    admin_routes.each do |action, path|
      [ nil, "wrong" ].each do |key|
        visit(path, key:)
        assert_response :not_found, action
      end
    end
    assert_empty recorded
  end

  test "a row that is not there, a bad since, and a delete record nothing" do
    %w[/call_transcripts/2 /diagnostic_logs/2].each do |path|
      visit path
      assert_response :not_found, path
    end
    %w[/feedback /call_transcripts /diagnostic_logs /repair_cases].each do |path|
      visit path, since: "yesterday"
      assert_response :bad_request, path
    end
    delete "/admin/tester_requests/1", headers: { "X-Otto-Admin-Key" => KEY }
    assert_response :no_content

    assert_empty recorded
  end

  test "the control center and what it asks again every minute record nothing" do
    %w[/admin /admin/metrics /admin/bills].each do |path|
      visit path
      assert_response :ok, path
    end

    assert_empty recorded
  end

  test "the control center lists what was opened, the latest first" do
    visit "/feedback"
    travel 1.hour
    visit "/call_transcripts"
    visit "/call_transcripts/1"
    travel 1.hour
    visit "/admin/metrics"

    assert_equal [
      { "dataset" => "call_transcripts", "reads" => 2, "rows" => 2, "last_at" => "2027-03-01T16:00:00Z" },
      { "dataset" => "feedbacks", "reads" => 1, "rows" => 1, "last_at" => "2027-03-01T15:00:00Z" }
    ], response.parsed_body.fetch("data_reads")
  end
end
