require "test_helper"

class AppCheckConsultsTest < ServerTestCase
  include ConsultRequests
  include AppCheckFlow

  test "with the switch on, a consult is refused before the model is asked, and answered once the install passed" do
    set_up_app_check(enforced_from: Date.current)
    token = register

    refused = nil
    log = capture_log { refused = consult(token) }

    assert_equal "403", refused.code
    assert_equal [ %w[error why], "app_check" ], [ json(refused).keys.sort, json(refused)["why"] ]
    assert_includes log, "consult why=offer_after_codes outcome=refused status=403 refused_for=app_check"
    assert_empty opus_requests

    Install.authenticate(token).create_app_check!(platform: "ios", outcome: :passed, reasons: [], evidence: {}, checked_at: Time.current)
    opus_answers

    assert_equal "201", consult(token).code
  end
end
