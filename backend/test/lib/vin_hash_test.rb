require "test_helper"

class VinHashTest < ActiveSupport::TestCase
  test "a VIN written as one code, or split by spaces or dashes, is found in text" do
    [
      "My VIN is 1HGCM82633A004352.",
      "My VIN is 1HG CM826 33A004352, thanks.",
      "It's 1HG-CM826-33A-004352",
      "vin 1hgcm 8263 3a00 4352",
      "1 H G C M 8 2 6 3 3 A 0 0 4 3 5 2"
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
end
