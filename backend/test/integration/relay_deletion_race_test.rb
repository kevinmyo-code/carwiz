require "test_helper"

class RelayDeletionRaceTest < RelayTestCase
  include DeletionRace

  def upgrade_once(token)
    uri = URI(backend_url(LIVE))
    Net::HTTP.start(uri.host, uri.port, read_timeout: CLIENT_WAIT_S, max_retries: 0) { it.request(Net::HTTP::Get.new(uri, upgrade_headers(token))) }
  rescue EOFError => e
    e
  end

  test "a model call counted as its install is deleted is unauthorized and Gemini hears nothing" do
    token = register
    install_id = Install.authenticate(token).id

    response = deleted_after_authentication { relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), "{}") }

    assert_equal "401", response.code
    assert @gemini.requests.empty?
    assert_equal 0, UsageTurn.where(install_id:).count
  end

  test "speech asked for as its install is deleted is unauthorized and Gemini hears nothing" do
    token = register
    Install.authenticate(token).count_turn("call-1", day: Date.current, limit: Rails.configuration.x.daily_turn_limit)

    response = deleted_after_authentication { relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token, turn: "call-1"), "{}") }

    assert_equal "401", response.code
    assert @gemini.requests.empty?
  end

  test "a socket opened as its install is deleted is unauthorized and Gemini hears nothing" do
    token = register

    response = deleted_after_authentication { upgrade_once(token) }

    assert_equal "401", response.try(:code), response.inspect
    assert @gemini.live_in.empty?
  end
end
