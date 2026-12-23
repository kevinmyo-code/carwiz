require "test_helper"

class ModelMatcherTest < ActiveSupport::TestCase
  def listed(make, model_year) = NhtsaFixtures.new.api.models(make:, model_year:)

  def match(make, model, model_year) = ModelMatcher.match(make:, model:, listed: listed(make, model_year))

  test "a name NHTSA lists matches exactly, whatever its case" do
    found = match("BMW", "m3", 2011)

    assert_equal :exact, found.kind
    assert_equal [ "M3" ], found.nhtsa_models
  end

  test "a name that differs only in spaces or punctuation matches as normalized" do
    assert_equal ModelMatch.new(kind: :normalized, nhtsa_models: [ "335I", "335I XDRIVE" ]), match("BMW", "335 i", 2011)
    assert_equal ModelMatch.new(kind: :normalized, nhtsa_models: [ "CR-V" ]),
      ModelMatcher.match(make: "HONDA", model: "CRV", listed: [ "CIVIC", "CR-V", "CR-Z" ])
  end

  test "a BMW model number matches its series and keeps its own name for recalls" do
    assert_equal ModelMatch.new(kind: :exact, nhtsa_models: [ "3 SERIES", "330I" ]), match("BMW", "330i", 2004)
    assert_equal ModelMatch.new(kind: :alias, nhtsa_models: [ "3 SERIES", "330I" ]),
      ModelMatcher.match(make: "BMW", model: "330i", listed: [ "3 SERIES", "5 SERIES" ])
  end

  test "a listed BMW series also asks for each model number in it, where NHTSA files its recalls" do
    expected = ModelMatch.new(kind: :exact, nhtsa_models: [ "3 SERIES", "325CI", "325I", "325XI", "330CI", "330I", "330XI" ])

    assert_equal expected, match("BMW", "3 Series", 2004)
    assert_equal expected.with(kind: :normalized), match("BMW", "3-Series", 2004)
  end

  test "a listed cab name also asks for its base name, where NHTSA files its recalls" do
    assert_equal ModelMatch.new(kind: :exact, nhtsa_models: [ "F-150", "F-150 SUPERCAB" ]), match("FORD", "F-150 SuperCab", 2013)
  end

  test "a BMW series matches every model number NHTSA lists for it" do
    found = match("BMW", "3 Series", 2011)

    assert_equal :alias, found.kind
    assert_includes found.nhtsa_models, "335I"
    assert_includes found.nhtsa_models, "328I XDRIVE"
    assert_not_includes found.nhtsa_models, "528I"
  end

  test "a Mercedes model number matches its class" do
    found = ModelMatcher.match(make: "MERCEDES-BENZ", model: "C300", listed: [ "C-CLASS", "CLA-CLASS", "E-CLASS" ])

    assert_equal ModelMatch.new(kind: :alias, nhtsa_models: [ "C-CLASS", "C300" ]), found
  end

  test "a base name matches every body NHTSA lists under it, and the base name itself" do
    bodies = [ "F-150", "F-150 REGULAR CAB", "F-150 SUPER CREW", "F-150 SUPERCAB" ]

    assert_equal ModelMatch.new(kind: :normalized, nhtsa_models: bodies), match("FORD", "F150", 2013)
    assert_equal ModelMatch.new(kind: :family, nhtsa_models: bodies),
      ModelMatcher.match(make: "FORD", model: "F150", listed: bodies.drop(1) + [ "F-250 SUPERCAB" ])
  end

  test "a name NHTSA does not list matches nothing" do
    assert_predicate match("BMW", "Corolla", 2011), :none?
    assert_predicate match("FORD", "F-15", 2013), :none?
  end

  test "spoken makes reach NHTSA's make names" do
    assert_equal "CHEVROLET", VehicleAliases.make("chevy")
    assert_equal "MERCEDES-BENZ", VehicleAliases.make("Mercedes")
    assert_equal "LAND ROVER", VehicleAliases.make(" land  rover ")
  end

  test "a make has one name whatever its spaces, hyphens, and case" do
    [ "Mercedes-Benz", "Mercedes Benz", "mercedes-benz", "MERCEDESBENZ", "Mercedes - Benz" ].each { assert_equal "MERCEDES-BENZ", VehicleAliases.make(it), it }
    VehicleAliases::TWO_WORD_MAKES.each do |listed|
      [ " ", "-", "" ].each { |gap| assert_equal listed, VehicleAliases.make(listed.downcase.gsub(/[ -]/, gap)), gap.inspect }
    end
  end

  test "a make in no table stays as it was typed, in capitals" do
    assert_equal "CITRO\u00CBN DS", VehicleAliases.make(" Citro\u00EBn  ds ")
    assert_equal "HARLEY DAVIDSON", VehicleAliases.make("Harley Davidson")
    assert_equal "", VehicleAliases.make(nil)
  end
end
