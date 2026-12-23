require "test_helper"

class ColumnSealTest < ActiveSupport::TestCase
  include SealSwitch

  DEEP = (%({"p":) * 5_000 + "1" + "}" * 5_000).freeze
  ALMOST_SEALED = [
    %({"p":"x","h":{}}), %({"p":"x","h":"y"}), %({"p":5}), %({"p":5,"h":{"iv":1,"at":2}}), %({"p":"%%%","h":{"iv":"%","at":"%"}}),
    "[]", "{}", "null", "5", " ", "", "{", DEEP, "José 🚗\n{\"p\":\"x\"}"
  ].freeze
  OPENS_NOWHERE = %({"p":"eA==","h":{"iv":"#{"A" * 16}","at":"#{"A" * 22}=="}}).freeze
  TURNS = [ { "who" => "user", "at_ms" => 1, "text" => "José says it hisses. " * 20, "photo" => false } ].freeze
  SECRET_OF_THE_SAMPLE = ("only-for-this-test-" * 4).freeze
  SEALED_BY_V0_1_200 = %({"p":"NISARM8Ny77uBobD40GLJqdsGyybIH24lD0mpkf9qurETMXxtq4=","h":{"iv":"HGeYY00B4ZgqezD3","at":"O5iH5rrlZmOYIZd06wTg6w==","c":true}}).freeze

  setup { @install = Install.register.first }

  def said(text)
    @install.feedbacks.create!(kind: "suggestion", summary: "A summary", user_said: text, app_version: "1", platform: "ios")
  end

  def transcript(**lists)
    @install.call_transcripts.create!(call_id: SecureRandom.uuid, turns: TURNS, turns_withheld: 0, tools: [], started_at: Time.current, length_ms: 1,
      app_version: "1", platform: "ios", uploaded_at: Time.current, **lists)
  end

  def read_back(record) = [ true, false ].map { |on| with_seal(on) { record.class.find(record.id) } }

  def copied_from_another_row = with_seal(true) { stored(said("Another report."), :user_said) }

  def with_older_secret(old)
    secrets = ColumnSeal::Keys.method(:secrets)
    ColumnSeal::Keys.define_singleton_method(:secrets) { [ old, *secrets.call ] }
    yield
  ensure
    ColumnSeal::Keys.define_singleton_method(:secrets, secrets)
  end

  test "any text comes back as it was written, with the switch on and off" do
    [ *ALMOST_SEALED, OPENS_NOWHERE, OPENS_NOWHERE.sub("}}", %(,"c":true}})), copied_from_another_row ].product([ true, false ]).each do |text, on|
      row = with_seal(on) { said(text) }

      assert_equal [ text, text ], read_back(row).map(&:user_said), "switch #{on}, #{text.first(60)}"
    end
  end

  test "with the switch off, only text that looks sealed is sealed" do
    with_seal(false) do
      ALMOST_SEALED.each { |text| assert_equal text, stored(said(text), :user_said) }
      [ OPENS_NOWHERE, copied_from_another_row ].each { |text| refute_equal text, stored(said(text), :user_said) }
    end
  end

  test "with the switch on, every text is sealed, and the same text differs each time" do
    with_seal(true) do
      ALMOST_SEALED.each { |text| assert ColumnSeal.new.encrypted?(stored(said(text), :user_said)), text.first(60) }
      assert_equal 2, Array.new(2) { stored(said("Same words."), :user_said) }.uniq.size
    end
  end

  test "text that an older server stored is read as it is" do
    row = said("x")
    ALMOST_SEALED.each do |text|
      store(row, :user_said, text)

      assert_equal [ text, text ], read_back(row).map(&:user_said), text.first(60)
    end
  end

  test "text in another encoding is sealed and comes back" do
    with_seal(true) do
      row = said("Only plain letters.".encode(Encoding::US_ASCII))

      refute_includes stored(row, :user_said), "letters"
      assert_equal "Only plain letters.", Feedback.find(row.id).user_said
    end
  end

  test "text that a plain column refuses is refused with the switch on too" do
    { "a null byte" => "a\0b", "a broken character" => "a\xFFb" }.each do |name, text|
      [ true, false ].each { |on| with_seal(on) { assert_raises(ArgumentError, "#{name}, #{on}") { said(text) } } }
    end
  end

  test "a list is sealed inside its jsonb column and read back from it, and so is an empty default" do
    row = with_seal(true) { transcript }

    assert_equal %w[object object object], %w[turns log tool_answers].map { stored(row, "jsonb_typeof(#{it})") }
    read_back(row).each { assert_equal [ TURNS, [], [] ], it.values_at(:turns, :log, :tool_answers) }
    refute CallTranscript.find(row.id).changed?
  end

  test "a list is stored as a list with the switch off" do
    row = with_seal(false) { transcript(log: [ { "at_ms" => 0, "line" => OPENS_NOWHERE } ]) }

    assert_equal %w[array array array], %w[turns log tool_answers].map { stored(row, "jsonb_typeof(#{it})") }
    read_back(row).each { assert_equal OPENS_NOWHERE, it.log.dig(0, "line") }
  end

  test "a sealed value that was changed raises, in a text and in a jsonb column" do
    report, call = with_seal(true) { [ said("It hisses."), transcript ] }
    { report => :user_said, call => :turns }.each do |row, column|
      store(row, column, stored(row, column).sub(/("p": ?")(.)/) { "#{$1}#{$2 == "A" ? "B" : "A"}" })

      read_back(row).each { |read| assert_raises(ActiveRecord::Encryption::Errors::Decryption) { read.public_send(column) } }
    end
  end

  test "a value that was copied out of the database opens by hand" do
    report, call = with_seal(true) { [ said("It hisses."), transcript ] }

    assert_equal "It hisses.", ColumnSeal.new.decrypt(stored(report, :user_said), key_provider: ColumnSeal::Keys)
    assert_equal TURNS, JSON.parse(ColumnSeal.new.decrypt(stored(call, :turns), key_provider: ColumnSeal::Keys))
  end

  test "text that release v0.1.200 sealed still opens" do
    with_secret_key_base(SECRET_OF_THE_SAMPLE) do
      assert_equal "It hisses when it is cold. " * 8, ColumnSeal.new.decrypt(SEALED_BY_V0_1_200, key_provider: ColumnSeal::Keys)
    end
  end

  test "after the secret changes, the old key opens the old rows until they are sealed again with the new one" do
    row = with_seal(true) { said("It hisses.") }
    old = Rails.application.key_generator(Rails.application.secret_key_base).generate_key(ColumnSeal::PURPOSE, 32)

    with_secret_key_base("another-secret-" * 5) do
      assert_raises(ActiveRecord::Encryption::Errors::Decryption) { Feedback.find(row.id).user_said }
      with_older_secret(old) do
        assert_equal "It hisses.", Feedback.find(row.id).user_said
        newer = with_seal(true) { said("It hums.") }
        assert_equal "It hums.", Feedback.find(newer.id).user_said
        with_seal(true) { Feedback.find_each { |kept| kept.with_lock { kept.encrypt } } }
      end
      assert_equal "It hisses.", Feedback.find(row.id).user_said
    end
  end
end
