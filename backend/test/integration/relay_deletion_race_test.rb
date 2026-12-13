require "test_helper"

class RelayDeletionRaceTest < RelayTestCase
  include DeletionRace

  test "a model call counted as its install is deleted is unauthorized and Gemini hears nothing" do
    token = register
    install_id = Install.authenticate(token).id

    response = deleted_after_authentication { relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), "{}") }

    assert_equal "401", response.code
    assert @gemini.requests.empty?
    assert_equal 0, UsageTurn.where(install_id:).count
  end
end
