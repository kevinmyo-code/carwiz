require "test_helper"

class InstallDeletionRaceTest < ActionDispatch::IntegrationTest
  include DeletionRace

  setup do
    @token = register
    @install_id = Install.authenticate(@token).id
  end

  def rows_left
    [ Install.where(id: @install_id), UsageTurn.where(install_id: @install_id) ].sum(&:count)
  end

  test "a delete that loses the race to another delete is unauthorized" do
    deleted_after_authentication { delete "/install", headers: bearer(@token) }

    assert_response :unauthorized
    assert_equal 0, rows_left
  end

  test "a turn counted as its install is deleted is unauthorized and leaves no row" do
    deleted_after_authentication { post "/usage/turns", params: { turn_id: "turn-1", kind: "alert" }, headers: bearer(@token), as: :json }

    assert_response :unauthorized
    assert_equal 0, rows_left
  end
end
