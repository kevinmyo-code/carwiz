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

  test "a split VIN is found in either case, at the end of a run, and next to punctuation" do
    [
      "1hg cm826 33a004352",
      "2009 1HG CM826 33A004352",
      "civic-1HG-CM826-33A004352",
      "(1HG CM826 33A004352)",
      "1HG CM826 33A004352, 48000 miles",
      "1 1 1HG CM826 33A004352"
    ].each { assert VinHash.in_text?(it), it }
  end

  test "a VIN split by any run of spaces, tabs, or line breaks is found" do
    [ "1HG  CM826 33A004352", "1HG\tCM826\n33A004352", "My VIN is\n1HGCM8263\r\n3A004352", "1HG\u00A0CM826 \u00A033A004352" ].each { assert VinHash.in_text?(it), it.inspect }
  end

  test "chunks that a VIN cannot hold are not joined into one" do
    [
      "v1.1HG CM826 33A004352",
      "1HG CM826 33A004352B",
      "1HG CM826 33A0043521",
      "1HG CM826 33A00435B",
      "1HG.CM826.33A004352",
      "1HG CM826 33AO04352",
      "FORD 1HG CM826 33A00",
      "HGCM 1826 33A004352",
      "12345 67890 1234567",
      "1234567890123 A 4352"
    ].each { refute VinHash.in_text?(it), it }
  end

  test "a megabyte of text is checked in a fraction of a second, whatever it holds" do
    [ "the car shakes at idle ", "a ", "1 ", "1HGCM8263 A00435 ", "a" ].each do |piece|
      text = piece * (1_000_000 / piece.length)
      started = Process.clock_gettime(Process::CLOCK_THREAD_CPUTIME_ID)
      refute VinHash.in_text?(text), piece
      assert_operator Process.clock_gettime(Process::CLOCK_THREAD_CPUTIME_ID) - started, :<, 1, piece
    end
  end
end
