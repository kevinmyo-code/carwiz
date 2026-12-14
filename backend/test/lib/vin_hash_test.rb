require "test_helper"

class VinHashTest < ActiveSupport::TestCase
  test "a VIN written as one code, or read out in chunks split by spaces or dashes, is found in text" do
    [
      "My VIN is 1HGCM82633A004352.",
      "vin 1hgcm8263 3a004352",
      "My VIN is 1HG CM826 33A004352, thanks.",
      "It's 1HG-CM826-33A004352",
      "It's 1HG-CM826-33A-004352",
      "My VIN is 1 H G C M 8 2 6 3 3 A 0 0 4 3 5 2",
      "the vin is 1HGCM82633A 004352",
      "VIN 1HG CM82633A004352"
    ].each { assert VinHash.in_text?(it), it }
  end

  test "ordinary words, numbers, and codes are not a VIN" do
    [
      "The app keeps disconnecting from my adapter at 48,000 miles.",
      "the app keeps crashes when I open it",
      "Codes P0301 P0420 P0171 came up",
      "Call me at 555-123-4567 or 555 987 6543",
      "Show my fuel economy in mpg"
    ].each { refute VinHash.in_text?(it), it }
  end

  test "real car talk is not a VIN" do
    CarTalk::WITHOUT_A_VIN.each { refute VinHash.in_text?(it), it }
  end
end
