require "test_helper"

class InstallDeletionTest < ActionDispatch::IntegrationTest
  setup do
    @token = register
    @other = register
    [ @token, @other ].each { |token| use(token) }
    @install, @other_install = [ @token, @other ].map { Install.authenticate(it) }
    [ @install, @other_install ].each { it.count_knowledge_lookup(at: Time.current) }
  end

  def use(token)
    post "/usage/turns", params: { turn_id: "turn-1" }, headers: bearer(token), as: :json
    post "/turn_records", params: { records: [ turn_record ] }, headers: bearer(token), as: :json
  end

  def turn_record
    {
      turn_id: "turn-1",
      user_text: "What does P0301 mean?",
      otto_text: "Cylinder 1 is misfiring.",
      tool_calls: [],
      step_ms: {},
      model: "gemini-flash",
      prompt_version: "otto-1",
      vin: "1HGCM82633A004352"
    }
  end

  def rows_of(install)
    [
      Install.where(id: install.id), UsageTurn.where(install_id: install.id), TurnRecord.where(install_id: install.id),
      KnowledgeLookupHour.where(install_id: install.id)
    ].map(&:count)
  end

  test "an install deletes itself with its usage, turn records, and lookup counts" do
    delete "/install", headers: bearer(@token)

    assert_response :no_content
    assert_equal [ 0, 0, 0, 0 ], rows_of(@install)
  end

  test "deleting one install leaves every other install's rows" do
    delete "/install", headers: bearer(@token)

    assert_equal [ 1, 1, 1, 1 ], rows_of(@other_install)
  end

  test "the token stops working once its install is deleted" do
    delete "/install", headers: bearer(@token)

    get "/install", headers: bearer(@token)

    assert_response :unauthorized
  end

  test "a repeated delete is unauthorized and changes nothing" do
    delete "/install", headers: bearer(@token)

    delete "/install", headers: bearer(@token)

    assert_response :unauthorized
    assert_equal [ 1, 1, 1, 1 ], rows_of(@other_install)
  end

  test "a missing token is unauthorized and deletes nothing" do
    delete "/install"

    assert_response :unauthorized
    assert_equal [ [ 1, 1, 1, 1 ], [ 1, 1, 1, 1 ] ], [ rows_of(@install), rows_of(@other_install) ]
  end

  test "a wrong token is unauthorized and deletes nothing" do
    delete "/install", headers: bearer("not-a-real-token")

    assert_response :unauthorized
    assert_equal [ [ 1, 1, 1, 1 ], [ 1, 1, 1, 1 ] ], [ rows_of(@install), rows_of(@other_install) ]
  end
end
